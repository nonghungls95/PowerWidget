package com.example.powerwidget;

public class ScreenOffWidget extends BaseWidget {
    int layout() { return R.layout.widget_screen_off; }
    int globalAction() { return Actions.LOCK; }
}
