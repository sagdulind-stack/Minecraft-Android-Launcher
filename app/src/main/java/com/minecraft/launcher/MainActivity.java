package com.minecraft.launcher;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String PREFS = "launcher_preferences";
    private static final String DARK = "dark_theme";
    private boolean dark;
    private LinearLayout content;

    @Override protected void onCreate(Bundle state) {
        dark = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(DARK, false);
        super.onCreate(state);
        render("Главная");
    }

    private int bg() { return Color.parseColor(dark ? "#101114" : "#F5F6F8"); }
    private int panel() { return Color.parseColor(dark ? "#1B1D23" : "#FFFFFF"); }
    private int fg() { return Color.parseColor(dark ? "#F4F5F7" : "#17191F"); }
    private int muted() { return Color.parseColor(dark ? "#A6AAB5" : "#6C7280"); }
    private int accent() { return Color.parseColor(dark ? "#8AA8FF" : "#3867E8"); }

    private TextView label(String value, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(fg());
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private void render(String page) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(16), dp(20), dp(10));
        root.setBackgroundColor(bg());

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("MINECRAFT  /  ANDROID", 12, true);
        brand.setTextColor(accent());
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        Button theme = new Button(this);
        theme.setText(dark ? "☀" : "☾");
        theme.setOnClickListener(v -> {
            dark = !dark;
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(DARK, dark).apply();
            render(page);
        });
        header.addView(theme);
        root.addView(header);

        TextView title = label(page, 28, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(18);
        titleParams.bottomMargin = dp(12);
        root.addView(title, titleParams);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        populate(page);

        LinearLayout navigation = new LinearLayout(this);
        String[] pages = {"Главная", "Серверы", "Загрузки", "Дополнения", "Ресурсы", "Настройки"};
        for (String item : pages) {
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setTextSize(9);
            button.setText(item.equals("Дополнения") ? "Add-ons" : item);
            button.setOnClickListener(v -> render(item));
            navigation.addView(button, new LinearLayout.LayoutParams(0, dp(52), 1));
        }
        root.addView(navigation);
        setContentView(root);
    }

    private void populate(String page) {
        switch (page) {
            case "Главная":
                card("Добро пожаловать", "Управляйте Java- и Bedrock-совместимыми серверами Minecraft с телефона.");
                card("Мои серверы", "Здесь будут отображаться созданные серверные профили.");
                card("Состояние устройства", "Мониторинг RAM, CPU и температуры подключается отдельным модулем.");
                card("Бета-версия", "0.1.0-beta · Разработка продолжается.");
                break;
            case "Серверы":
                card("Серверные профили", "У каждого сервера будут собственные миры, настройки, логи, плагины, моды и пакеты.");
                card("Движки", "Vanilla · Paper · Purpur · Folia · Spigot/Bukkit · Fabric · Forge · NeoForge · Quilt · Bedrock-совместимые движки.");
                break;
            case "Загрузки":
                card("Каталог версий", "Версии и ядра будут загружаться из официальных источников с проверкой контрольных сумм.");
                card("Java Runtime", "Подбор Android-совместимой Java Runtime с учётом ABI и требований выбранной версии Minecraft.");
                break;
            case "Дополнения":
                card("Моды и плагины", "Планируются Modrinth и проверяемые проекты SourceForge с фильтрами совместимости.");
                card("Marketplace", "Экспериментальный импорт только доступных и разрешённых файлов. DRM и шифрование не обходятся.");
                card("Импорт", "Выбор .mcaddon и .mcpack через системный файловый диалог Android.");
                break;
            case "Ресурсы":
                card("Мониторинг", "RAM · CPU · температура. Данные будут подключены к системному мониторингу Android.");
                card("Защита", "При нехватке ресурсов блокируется запуск новых серверов; уже работающие серверы не завершаются автоматически.");
                break;
            default:
                card("Внешний вид", "Доступны светлая и тёмная темы. Используйте переключатель в верхней части экрана.");
                card("О приложении", "Minecraft Android Launcher BETA · Android / Java.");
                card("Безопасность", "Не сохраняем пароли Microsoft. Для файлов используем системные разрешения Android.");
        }
    }

    private void card(String heading, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackgroundColor(panel());
        card.addView(label(heading, 17, true));
        TextView description = label(body, 13, false);
        description.setTextColor(muted());
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(7);
        card.addView(description, descriptionParams);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);
        content.addView(card, params);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
