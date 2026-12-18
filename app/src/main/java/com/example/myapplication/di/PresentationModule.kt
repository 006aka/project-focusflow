package com.example.myapplication.di

import com.example.myapplication.presentation.app.AppViewModel
import com.example.myapplication.presentation.auth.AuthViewModel
import com.example.myapplication.presentation.details.TaskDetailsViewModel
import com.example.myapplication.presentation.edit.EditTaskViewModel
import com.example.myapplication.presentation.quotes.QuotesViewModel
import com.example.myapplication.presentation.settings.SettingsViewModel
import com.example.myapplication.presentation.tasks.TasksViewModel
import com.example.myapplication.presentation.timer.TimerViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Koin passes SavedStateHandle with the navigation arguments on its own. */
val presentationModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::AuthViewModel)
    viewModelOf(::TasksViewModel)
    viewModelOf(::TaskDetailsViewModel)
    viewModelOf(::EditTaskViewModel)
    viewModelOf(::TimerViewModel)
    viewModelOf(::QuotesViewModel)
    viewModelOf(::SettingsViewModel)
}
