package com.example.powerwidget;

public class PowerMenuWidget extends BaseWidget {
    int layout() { return R.layout.widget_power_menu; }
    int globalAction() { return Actions.POWER; }
}
