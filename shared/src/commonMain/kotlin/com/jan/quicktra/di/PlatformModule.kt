package com.jan.quicktra.di

import org.koin.core.module.Module

/** Platform bindings: the single DataStore instance, whose file path differs per platform. */
expect val platformModule: Module
