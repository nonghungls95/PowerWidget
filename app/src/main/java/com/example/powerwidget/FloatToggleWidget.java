package com.example.powerwidget;

public class FloatToggleWidget extends BaseWidget {
    int layout() { return R.layout.widget_float_toggle; }
    int globalAction() { return Actions.TOGGLE_FLOAT; }
}
