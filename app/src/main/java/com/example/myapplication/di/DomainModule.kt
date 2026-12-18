package com.example.myapplication.di

import com.example.myapplication.domain.usecase.AuthenticateUseCase
import com.example.myapplication.domain.usecase.FinishSessionUseCase
import com.example.myapplication.domain.usecase.ObserveTasksUseCase
import com.example.myapplication.domain.usecase.SaveTaskUseCase
import com.example.myapplication.domain.usecase.SignOutUseCase
import com.example.myapplication.domain.usecase.ToggleTaskUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule = module {
    factoryOf(::AuthenticateUseCase)
    factoryOf(::SignOutUseCase)
    factoryOf(::ObserveTasksUseCase)
    factoryOf(::SaveTaskUseCase)
    factoryOf(::ToggleTaskUseCase)
    factoryOf(::FinishSessionUseCase)
}
