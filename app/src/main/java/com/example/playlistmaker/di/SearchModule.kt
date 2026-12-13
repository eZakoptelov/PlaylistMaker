package com.example.playlistmaker.di

import com.example.playlistmaker.search.data.api.ItunesApi
import com.example.playlistmaker.search.data.api.ItunesApiFactory
import com.example.playlistmaker.search.data.mapper.TrackMapper
import com.example.playlistmaker.search.data.storage.HistoryStorage
import com.example.playlistmaker.search.domain.usecase.AddToHistoryUseCase
import com.example.playlistmaker.search.domain.usecase.ClearHistoryUseCase
import com.example.playlistmaker.search.domain.usecase.GetSearchHistoryUseCase
import com.example.playlistmaker.search.domain.usecase.SearchUseCase
import com.example.playlistmaker.search.domain.usecase.impl.AddToHistoryUseCaseImpl
import com.example.playlistmaker.search.domain.usecase.impl.ClearHistoryUseCaseImpl
import com.example.playlistmaker.search.domain.usecase.impl.GetSearchHistoryUseCaseImpl
import com.example.playlistmaker.search.domain.usecase.impl.SearchUseCaseImpl
import com.example.playlistmaker.search.ui.viewmodel.SearchViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import org.koin.androidx.viewmodel.dsl.viewModel
import android.content.Context
import com.google.gson.Gson
import org.koin.core.qualifier.named

val searchModule = module {

    single<ItunesApi> { ItunesApiFactory.create() }
    single { TrackMapper() }

    single(named("app_prefs")) {
        androidContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }
    single { Gson() }
    single { HistoryStorage(get(named("app_prefs")),
        gson = get()) }

    // UseCases
    single<SearchUseCase> { SearchUseCaseImpl(get()) }
    single<GetSearchHistoryUseCase> { GetSearchHistoryUseCaseImpl(get()) }
    single<AddToHistoryUseCase> { AddToHistoryUseCaseImpl(get()) }
    single<ClearHistoryUseCase> { ClearHistoryUseCaseImpl(get()) }

    viewModel {
        SearchViewModel(
            searchUseCase = get(),
            getHistoryUseCase = get(),
            addToHistoryUseCase = get(),
            clearHistoryUseCase = get()
        )
    }
}
