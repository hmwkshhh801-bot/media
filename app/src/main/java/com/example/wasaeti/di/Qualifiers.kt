package com.example.wasaeti.di

import javax.inject.Qualifier

/** Marks the dispatcher used for disk and MediaStore work. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
