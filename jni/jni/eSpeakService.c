/*
 * Copyright (C) 2012-2017 Reece H. Dunn
 * Copyright (C) 2011 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * This file contains the JNI bindings to eSpeak used by SpeechSynthesis.java.
 *
 * Android Version: 4.0 (Ice Cream Sandwich)
 * API Version:     14
 */

#include <stdio.h>
#include <unistd.h>
#include <stdlib.h>
#include <stdatomic.h>
#include <stdbool.h>
#include <limits.h>
#include <string.h>
#include <jni.h>

#include "speak_lib.h"
#include "sonic.h"
#include <Log.h>

#define BUFFER_SIZE_IN_MILLISECONDS 300
#define MAX_SONIC_TARGET (espeakRATE_MAXIMUM * 10)

/* These are helpers for converting a jstring to wchar_t*.
 *
 * This assumes that wchar_t is a 32-bit (UTF-32) value.
 */
//@{

static const char *utf8_read(const char *in, wchar_t *c)
{
	if (((uint8_t)*in) < 0x80)
		*c = *in++;
	else switch (((uint8_t)*in) & 0xF0)
	{
	default:
		*c = ((uint8_t)*in++) & 0x1F;
		*c = (*c << 6) + (((uint8_t)*in++) & 0x3F);
		break;
	case 0xE0:
		*c = ((uint8_t)*in++) & 0x0F;
		*c = (*c << 6) + (((uint8_t)*in++) & 0x3F);
		*c = (*c << 6) + (((uint8_t)*in++) & 0x3F);
		break;
	case 0xF0:
		*c = ((uint8_t)*in++) & 0x07;
		*c = (*c << 6) + (((uint8_t)*in++) & 0x3F);
		*c = (*c << 6) + (((uint8_t)*in++) & 0x3F);
		*c = (*c << 6) + (((uint8_t)*in++) & 0x3F);
		break;
	}
	return in;
}

static wchar_t *unicode_string(JNIEnv *env, jstring str)
{
  if (str == NULL) return NULL;

  const char *utf8 = (*env)->GetStringUTFChars(env, str, NULL);
  wchar_t *utf32 = (wchar_t *)malloc((strlen(utf8) + 1) * sizeof(wchar_t));

  const char *utf8_current = utf8;
  wchar_t *utf32_current = utf32;
  while (*utf8_current)
  {
    utf8_current = utf8_read(utf8_current, utf32_current);
    ++utf32_current;
  }
  *utf32_current = 0;

  (*env)->ReleaseStringUTFChars(env, str, utf8);
  return utf32;
}

//@}

#define LOG_TAG "eSpeakService"
#ifdef NDEBUG
#define DEBUG false
#else
#define DEBUG true
#endif

enum synthesis_result {
  SYNTH_CONTINUE = 0,
  SYNTH_ABORT = 1
};

/* Keep these request results in sync with SpeechSynthesis.java. */
enum request_result {
  REQUEST_SUCCESS = 0,
  REQUEST_CANCELED = 1,
  REQUEST_ERROR = 2
};

enum delivery_result {
  DELIVERY_ERROR = 0,
  DELIVERY_OK = 1,
  DELIVERY_CANCELED = -1
};

/* Called only by the synthesis thread while Java owns CoreState.LOCK. */
extern void AndroidResetCanceledSynthesis(void);

static JavaVM *jvm = NULL;
jmethodID METHOD_nativeSynthCallback;
jmethodID METHOD_nativeSynthWordCallback;

/* Audio frames handed to the Java layer so far for the current request.
 * Reset by nativeSynthesize before each espeak_Synth call. */
static int frames_delivered = 0;

/* Optional post-synthesis time compression. Above 450 WPM, the core uses
 * clarity-oriented timing derived from eSpeak NG and Sonic performs the
 * remaining compression while preserving pitch. */
static float sonic_speed = 1.0f;
static sonicStream sonic_stream = NULL;
static int sonic_sample_rate = 22050;
static atomic_int sonic_failed;

/* The control thread changes only this atomic generation. A request captures
 * it before callback.start/configuration and passes that value to native entry.
 * Entry must never reset a stop that arrived while configuration was running.
 * active_generation is owned exclusively by the serialized synthesis thread. */
static atomic_uint cancellation_generation;
static unsigned int active_generation;
// Synchronous eSpeak stops its generator when a non-final callback aborts.
static int core_stops_after_callback;

static int request_canceled(void) {
  return atomic_load(&cancellation_generation) != active_generation;
}

static JNIEnv *getJniEnv() {
  JNIEnv *env = NULL;
  (*jvm)->AttachCurrentThread(jvm, &env, NULL);
  return env;
}

static void sonic_destroy_stream(void) {
  if (sonic_stream != NULL) {
    sonicDestroyStream(sonic_stream);
    sonic_stream = NULL;
  }
}

static int deliver_audio(JNIEnv *env, jobject object, short *samples, int count) {
  if (request_canceled()) return DELIVERY_CANCELED;
  if (count <= 0) return DELIVERY_OK;
  jbyteArray arrayAudioData = (*env)->NewByteArray(env, count * 2);
  if (arrayAudioData == NULL) return DELIVERY_ERROR;
  (*env)->SetByteArrayRegion(env, arrayAudioData, 0, count * 2,
                             (jbyte *) samples);
  if ((*env)->ExceptionCheck(env) || request_canceled()) {
    (*env)->DeleteLocalRef(env, arrayAudioData);
    return request_canceled() ? DELIVERY_CANCELED : DELIVERY_ERROR;
  }
  (*env)->CallVoidMethod(env, object, METHOD_nativeSynthCallback, arrayAudioData);
  (*env)->DeleteLocalRef(env, arrayAudioData);
  if (request_canceled()) return DELIVERY_CANCELED;
  if ((*env)->ExceptionCheck(env)) return DELIVERY_ERROR;
  frames_delivered += count;
  return DELIVERY_OK;
}

static int deliver_sonic_output(JNIEnv *env, jobject object, int flush) {
  if (request_canceled()) return DELIVERY_CANCELED;
  if (sonic_stream == NULL) return DELIVERY_OK;
  if (flush) {
    const int flushed = sonicFlushStream(sonic_stream);
    if (request_canceled()) return DELIVERY_CANCELED;
    if (!flushed) return DELIVERY_ERROR;
  }

  short output[8192];
  while (sonicSamplesAvailable(sonic_stream) > 0) {
    if (request_canceled()) return DELIVERY_CANCELED;
    int available = sonicSamplesAvailable(sonic_stream);
    int count = available > (int)(sizeof(output) / sizeof(output[0]))
                    ? (int)(sizeof(output) / sizeof(output[0]))
                    : available;
    int read = sonicReadShortFromStream(sonic_stream, output, count);
    if (request_canceled()) return DELIVERY_CANCELED;
    if (read <= 0) break;
    const int delivered = deliver_audio(env, object, output, read);
    if (delivered != DELIVERY_OK) return delivered;
  }
  return request_canceled() ? DELIVERY_CANCELED : DELIVERY_OK;
}

/* Callback from espeak.  Should call back to the TTS API */
static int DeliverSynthBuffer(short *audioData, int numSamples,
                         espeak_EVENT *events) {
  JNIEnv *env = getJniEnv();
  jobject object = (jobject)events->user_data;

  /* espeak marks the end of the request with a NULL buffer, not with a zero
   * sample count -- an empty buffer can legitimately occur mid-stream. */
  if (audioData == NULL || request_canceled()) {
    if (audioData == NULL && !request_canceled()
        && sonic_speed > 1.0f && !atomic_load(&sonic_failed)) {
      if (deliver_sonic_output(env, object, 1) == DELIVERY_ERROR) {
        atomic_store(&sonic_failed, 1);
      }
    }
    sonic_destroy_stream();
    /* Completion is delivered once, after nativeSynthesize returns its status. */
    return SYNTH_ABORT;
  }

  for (espeak_EVENT *event = events;
       event->type != espeakEVENT_LIST_TERMINATED; ++event) {
    if (request_canceled()) {
      sonic_destroy_stream();
      return SYNTH_ABORT;
    }
    if (event->type != espeakEVENT_WORD)
      continue;

    /* event->sample is an absolute frame index within the request, but it is
     * recorded inside WavegenFill2() before libsonic compresses the buffer, so
     * at sonic-accelerated rates (wpm above espeakRATE_MAXIMUM) it can point
     * past the audio actually produced.  Clamping to the current buffer keeps
     * it exact while sonic is idle and bounded by one buffer when it is not. */
    int marker = event->sample;
    if (sonic_speed > 1.0f) {
      marker = (int)((float) marker / sonic_speed);
    }
    if (marker < frames_delivered)
      marker = frames_delivered;
    else if (marker > frames_delivered + numSamples)
      marker = frames_delivered + numSamples;

    (*env)->CallVoidMethod(env, object, METHOD_nativeSynthWordCallback,
                           (jint) event->text_position, (jint) event->length,
                           (jint) marker);
    if (request_canceled() || (*env)->ExceptionCheck(env)) {
      if ((*env)->ExceptionCheck(env)) atomic_store(&sonic_failed, 1);
      sonic_destroy_stream();
      return SYNTH_ABORT;
    }
  }

  if (numSamples > 0) {
    if (sonic_speed > 1.0f && !atomic_load(&sonic_failed)) {
      if (sonic_stream == NULL) {
        sonic_stream = sonicCreateStream(sonic_sample_rate, 1);
        if (sonic_stream == NULL) {
          atomic_store(&sonic_failed, 1);
        } else {
          sonicSetSpeed(sonic_stream, sonic_speed);
        }
      }
      if (!atomic_load(&sonic_failed)) {
        if (request_canceled()) {
          sonic_destroy_stream();
          return SYNTH_ABORT;
        }
        const int written = sonicWriteShortToStream(sonic_stream, audioData, numSamples);
        const int delivered = request_canceled() ? DELIVERY_CANCELED
            : written ? deliver_sonic_output(env, object, 0) : DELIVERY_ERROR;
        if (delivered == DELIVERY_CANCELED) {
          sonic_destroy_stream();
          return SYNTH_ABORT;
        }
        if (delivered == DELIVERY_ERROR) {
          atomic_store(&sonic_failed, 1);
          sonic_destroy_stream();
        }
      }
    }
    if (atomic_load(&sonic_failed)) {
      sonic_destroy_stream();
      return SYNTH_ABORT;
    }
    if (sonic_speed <= 1.0f) {
      const int delivered = deliver_audio(env, object, audioData, numSamples);
      if (delivered != DELIVERY_OK) {
        if (delivered == DELIVERY_ERROR) atomic_store(&sonic_failed, 1);
        sonic_destroy_stream();
        return SYNTH_ABORT;
      }
    }
  }

  if (request_canceled()) {
    sonic_destroy_stream();
    return SYNTH_ABORT;
  }
  return SYNTH_CONTINUE;
}

static int SynthCallback(short *audioData, int numSamples, espeak_EVENT *events) {
  const int result = DeliverSynthBuffer(audioData, numSamples, events);
  if (audioData != NULL && result == SYNTH_ABORT) core_stops_after_callback = 1;
  return result;
}

#ifdef __cplusplus
extern "C" {
#endif /* __cplusplus */

JNIEXPORT jint
JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
  jvm = vm;
  JNIEnv *env;

  if ((*vm)->GetEnv(vm, (void **) &env, JNI_VERSION_1_6) != JNI_OK) {
    LOGE("Failed to get the environment using GetEnv()");
    return -1;
  }

  return JNI_VERSION_1_6;
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeClassInit(
    JNIEnv* env, jclass clazz) {
  if (DEBUG) LOGV("%s", __FUNCTION__);
  METHOD_nativeSynthCallback = (*env)->GetMethodID(env, clazz, "nativeSynthCallback", "([B)V");
  METHOD_nativeSynthWordCallback = (*env)->GetMethodID(env, clazz, "nativeSynthWordCallback", "(III)V");

  return JNI_TRUE;
}

JNIEXPORT jint
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeCreate(
    JNIEnv *env, jobject object, jstring path) {
  if (DEBUG) LOGV("%s [env=%p, object=%p]", __FUNCTION__, env, object);

  const char *c_path = path ? (*env)->GetStringUTFChars(env, path, NULL) : NULL;

  if (DEBUG) LOGV("Initializing with path %s", c_path);
  int sampleRate = espeak_Initialize(AUDIO_OUTPUT_SYNCHRONOUS, BUFFER_SIZE_IN_MILLISECONDS, c_path, 0);
  if (sampleRate > 0) sonic_sample_rate = sampleRate;

  if (c_path) (*env)->ReleaseStringUTFChars(env, path, c_path);

  return sampleRate;
}

JNIEXPORT jobject
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeGetVersion(
    JNIEnv *env, jclass clazz) {
  if (DEBUG) LOGV("%s", __FUNCTION__);
  return (*env)->NewStringUTF(env, espeak_Info(NULL));
}

JNIEXPORT jobjectArray
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeGetAvailableVoices(
    JNIEnv *env, jobject object) {
  if (DEBUG) LOGV("%s", __FUNCTION__);

  const espeak_VOICE **voices = espeak_ListVoices(NULL);
  if (voices == NULL) {
    LOGE("Unable to enumerate voices.");
    return NULL;
  }

  int count;

  // First, count the number of voices returned.
  for (count = 0; voices[count] != NULL; count++) {
    if (count >= INT_MAX / 4) return NULL;
  }

  // Next, create a Java String array.
  jclass string_class = (*env)->FindClass(env, "java/lang/String");
  if (string_class == NULL) return NULL;
  jobjectArray voicesArray = (jobjectArray) (*env)->NewObjectArray(
      env, count * 4, string_class, NULL);
  (*env)->DeleteLocalRef(env, string_class);
  if (voicesArray == NULL) return NULL;

  const espeak_VOICE *v;
  char gender_buf[12];
  char age_buf[12];

  // Finally, populate the array.
  for (int i = 0, voicesIndex = 0; (v = voices[i]) != NULL; i++) {
    const char *lang_name = v->languages + 1;
    const char *identifier = v->identifier;
    sprintf(gender_buf, "%d", v->gender);
    sprintf(age_buf, "%d", v->age);

    jstring lang = (*env)->NewStringUTF(env, lang_name);
    if (lang == NULL) return NULL;
    (*env)->SetObjectArrayElement(env, voicesArray, voicesIndex++, lang);
    (*env)->DeleteLocalRef(env, lang);
    if ((*env)->ExceptionCheck(env)) return NULL;
    jstring ident = (*env)->NewStringUTF(env, identifier);
    if (ident == NULL) return NULL;
    (*env)->SetObjectArrayElement(env, voicesArray, voicesIndex++, ident);
    (*env)->DeleteLocalRef(env, ident);
    if ((*env)->ExceptionCheck(env)) return NULL;
    jstring gender = (*env)->NewStringUTF(env, gender_buf);
    if (gender == NULL) return NULL;
    (*env)->SetObjectArrayElement(env, voicesArray, voicesIndex++, gender);
    (*env)->DeleteLocalRef(env, gender);
    if ((*env)->ExceptionCheck(env)) return NULL;
    jstring age = (*env)->NewStringUTF(env, age_buf);
    if (age == NULL) return NULL;
    (*env)->SetObjectArrayElement(env, voicesArray, voicesIndex++, age);
    (*env)->DeleteLocalRef(env, age);
    if ((*env)->ExceptionCheck(env)) return NULL;
  }

  return voicesArray;
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeSetVoiceByName(
    JNIEnv *env, jobject object, jstring name) {
  const char *c_name = name ? (*env)->GetStringUTFChars(env, name, NULL) : NULL;

  if (DEBUG) LOGV("%s(name=%s)", __FUNCTION__, c_name);

  const espeak_ERROR result = espeak_SetVoiceByName(c_name);

  if (c_name) (*env)->ReleaseStringUTFChars(env, name, c_name);

  switch (result) {
    case EE_OK:             return JNI_TRUE;
    case EE_INTERNAL_ERROR: LOGE("espeak_SetVoiceByName: internal error."); break;
    case EE_BUFFER_FULL:    LOGE("espeak_SetVoiceByName: buffer full."); break;
    case EE_NOT_FOUND:      LOGE("espeak_SetVoiceByName: not found."); break;
  }

  return JNI_FALSE;
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeSetVoiceByProperties(
    JNIEnv *env, jobject object, jstring language, jint gender, jint age) {
  const char *c_language = language ? (*env)->GetStringUTFChars(env, language, NULL) : NULL;

  if (DEBUG) LOGV("%s(language=%s, gender=%d, age=%d)", __FUNCTION__, c_language, gender, age);

  espeak_VOICE voice_select;
  memset(&voice_select, 0, sizeof(espeak_VOICE));
  voice_select.languages = c_language;
  voice_select.gender = (int) gender;
  voice_select.age = (int) age;

  const espeak_ERROR result = espeak_SetVoiceByProperties(&voice_select);

  if (c_language) (*env)->ReleaseStringUTFChars(env, language, c_language);

  switch (result) {
    case EE_OK:             return JNI_TRUE;
    case EE_INTERNAL_ERROR: LOGE("espeak_SetVoiceByProperties: internal error."); break;
    case EE_BUFFER_FULL:    LOGE("espeak_SetVoiceByProperties: buffer full."); break;
    case EE_NOT_FOUND:      LOGE("espeak_SetVoiceByProperties: not found."); break;
  }

  return JNI_FALSE;
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeSetParameter(
    JNIEnv *env, jobject object, jint parameter, jint value) {
  if (DEBUG) LOGV("%s(parameter=%d, value=%d)", __FUNCTION__, parameter, value);
  const espeak_ERROR result = espeak_SetParameter((espeak_PARAMETER)parameter, (int)value, 0);

  switch (result) {
    case EE_OK:             return JNI_TRUE;
    case EE_INTERNAL_ERROR: LOGE("espeak_SetParameter: internal error."); break;
    case EE_BUFFER_FULL:    LOGE("espeak_SetParameter: buffer full."); break;
    case EE_NOT_FOUND:      LOGE("espeak_SetParameter: not found."); break;
  }

  return JNI_FALSE;
}

JNIEXPORT jint
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeGetParameter(
    JNIEnv *env, jobject object, jint parameter, jint current) {
  if (DEBUG) LOGV("%s(parameter=%d, pitch=%d)", __FUNCTION__, parameter, current);
  return espeak_GetParameter((espeak_PARAMETER)parameter, (int)current);
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeSetPunctuationCharacters(
    JNIEnv *env, jobject object, jstring characters) {
  if (DEBUG) LOGV("%s)", __FUNCTION__);

  wchar_t *list = unicode_string(env, characters);
  const espeak_ERROR result = espeak_SetPunctuationList(list);
  free(list);
  switch (result) {
    case EE_OK:             return JNI_TRUE;
    case EE_INTERNAL_ERROR: LOGE("espeak_SetPunctuationList: internal error."); break;
    case EE_BUFFER_FULL:    LOGE("espeak_SetPunctuationList: buffer full."); break;
    case EE_NOT_FOUND:      LOGE("espeak_SetPunctuationList: not found."); break;
  }

  return JNI_FALSE;
}

JNIEXPORT jint
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeGetCancellationGeneration(
    JNIEnv *env, jclass clazz) {
  return (jint) atomic_load(&cancellation_generation);
}

JNIEXPORT void
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeResetCanceledSynthesis(
    JNIEnv *env, jobject object, jint generation) {
  if (atomic_load(&cancellation_generation) != (unsigned int) generation) {
    sonic_destroy_stream();
    AndroidResetCanceledSynthesis();
  }
}

JNIEXPORT jint
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeSynthesize(
    JNIEnv *env, jobject object, jstring text, jboolean isSsml, jint generation) {
  if (DEBUG) LOGV("%s", __FUNCTION__);
  active_generation = (unsigned int) generation;
  core_stops_after_callback = 0;
  frames_delivered = 0;
  sonic_destroy_stream();
  atomic_store(&sonic_failed, 0);
  if (request_canceled()) {
    AndroidResetCanceledSynthesis();
    return REQUEST_CANCELED;
  }
  const char *c_text = text ? (*env)->GetStringUTFChars(env, text, NULL) : NULL;
  if (c_text == NULL) {
    AndroidResetCanceledSynthesis();
    return request_canceled() ? REQUEST_CANCELED : REQUEST_ERROR;
  }
  unsigned int unique_identifier;

  espeak_SetSynthCallback(SynthCallback);
  if (request_canceled()) {
    (*env)->ReleaseStringUTFChars(env, text, c_text);
    AndroidResetCanceledSynthesis();
    return REQUEST_CANCELED;
  }
  const espeak_ERROR result = espeak_Synth(c_text, strlen(c_text), 0,  // position
               POS_CHARACTER, 0, // end position (0 means no end position)
               isSsml ? espeakCHARS_UTF8 | espeakSSML // UTF-8 encoded SSML
                      : espeakCHARS_UTF8,             // UTF-8 encoded text
               &unique_identifier, object);
  espeak_Synchronize();

  if (c_text) (*env)->ReleaseStringUTFChars(env, text, c_text);

  sonic_destroy_stream();
  const int canceled = request_canceled();
  const int output_failed = atomic_load(&sonic_failed);
  if (!core_stops_after_callback && (canceled || result != EE_OK || output_failed)) {
    AndroidResetCanceledSynthesis();
  }
  if (canceled) return REQUEST_CANCELED;

  switch (result) {
    case EE_OK:             return output_failed ? REQUEST_ERROR : REQUEST_SUCCESS;
    case EE_INTERNAL_ERROR: LOGE("espeak_Synth: internal error."); break;
    case EE_BUFFER_FULL:    LOGE("espeak_Synth: buffer full."); break;
    case EE_NOT_FOUND:      LOGE("espeak_Synth: not found."); break;
  }

  return REQUEST_ERROR;
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeSetSonicRate(
    JNIEnv *env, jobject object, jint rate) {
  if (rate > espeakRATE_MAXIMUM) {
    if (rate > MAX_SONIC_TARGET) rate = MAX_SONIC_TARGET;
    int adjusted_rate = espeak_SetSonicRate((int) rate);
    sonic_speed = (float) adjusted_rate / (float) espeakRATE_NORMAL;
  } else {
    sonic_speed = 1.0f;
    espeak_SetSonicRate(0);
  }
  return JNI_TRUE;
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeSetSmoothRate(
    JNIEnv *env, jobject object, jint rate) {
  // Match the Java native-rate cap. Unlike legacy boost, keep exactly the same
  // core timing on either side of the handoff; only Sonic's factor changes.
  const int threshold = 300;
  if (rate > MAX_SONIC_TARGET) rate = MAX_SONIC_TARGET;
  espeak_SetSonicRate(0);
  sonic_speed = rate > threshold ? (float) rate / (float) threshold : 1.0f;
  return JNI_TRUE;
}

JNIEXPORT jboolean
JNICALL Java_com_reecedunn_espeak_SpeechSynthesis_nativeStop(
    JNIEnv *env, jobject object) {
  if (DEBUG) LOGV("%s", __FUNCTION__);
  atomic_fetch_add(&cancellation_generation, 1);

  return JNI_TRUE;
}

#ifdef __cplusplus
}
#endif /* __cplusplus */
