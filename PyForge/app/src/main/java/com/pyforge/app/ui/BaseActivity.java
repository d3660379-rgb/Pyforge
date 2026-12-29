package com.pyforge.app.ui;

import android.content.Context;

import androidx.appcompat.app.AppCompatActivity;

import com.pyforge.app.LocaleHelper;

abstract class BaseActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }
}
