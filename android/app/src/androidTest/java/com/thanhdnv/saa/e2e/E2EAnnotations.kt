package com.thanhdnv.saa.e2e

/**
 * An on-device end-to-end test class: the real app, a real Google account and the local Supabase. Needs the
 * `googleAccount` runner argument and a prepared device, so the normal instrumented run excludes it
 * (`notAnnotation` in app/build.gradle.kts). Run it with `android/scripts/e2e/run-e2e-on-device.sh` only.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS)
annotation class E2E

/**
 * One step of a journey that spans process deaths. Each step runs in its own `am instrument` call (a cold start),
 * in order, with host actions (force-stop, offline/online) in between; the script excludes steps from the
 * single-process run.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class E2EJourneyStep
