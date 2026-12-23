package gg.dropparty;

class UiTheme {
    int panel, line, accent, text;

    UiTheme(int panel, int line, int accent, int text) {
        this.panel = panel;
        this.line = line;
        this.accent = accent;
        this.text = text;
    }

    static UiTheme get(int theme) {
        return switch (theme) {
            case 1 -> new UiTheme(0xFF143A22, 0xFFFF4444, 0xFFFF4444, 0xFFFFFFFF);
            case 2 -> new UiTheme(0xFF183A5C, 0xFF9FE8FF, 0xFF9FE8FF, 0xFFFFFFFF);
            default -> new UiTheme(0xFF181430, 0xFFFFC83D, 0xFFFFC83D, 0xFFFFFFFF);
        };
    }
}
