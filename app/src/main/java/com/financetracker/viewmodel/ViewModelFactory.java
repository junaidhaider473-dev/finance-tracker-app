package com.financetracker.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

/**
 * Required because FinanceViewModel takes Application as a parameter.
 * AndroidViewModel handles this automatically, but having a factory
 * makes it explicit and reusable across all activities.
 */
public class ViewModelFactory extends ViewModelProvider.AndroidViewModelFactory {

    private final Application application;

    public ViewModelFactory(Application application) {
        super(application);
        this.application = application;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(FinanceViewModel.class)) {
            return (T) new FinanceViewModel(application);
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
