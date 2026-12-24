package ru.nursultan.port.ui;

record KeyBind(int code) {
    static final KeyBind NONE = new KeyBind(-1);
    static KeyBind keyboard(int code) { return new KeyBind(code); }
    static KeyBind mouse(int button) { return new KeyBind(button); }
    String getDisplayName() { return code < 0 ? "Нет" : HudKeyNames.name(code); }
}
