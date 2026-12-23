package com.jan.quicktra.di

import org.koin.core.module.Module

/** Platform bindings: the single DataStore and database, whose file paths differ, and the HTTP engine. */
expect val platformModule: Module
