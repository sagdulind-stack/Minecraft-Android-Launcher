package com.minecraft.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import com.minecraft.launcher.core.addons.AddonImporter;
import com.minecraft.launcher.core.addons.ModrinthInstaller;
import com.minecraft.launcher.core.download.ProjectCatalog;
import com.minecraft.launcher.core.engines.EngineCatalog;
import com.minecraft.launcher.core.performance.DeviceResourceMonitor;
import com.minecraft.launcher.core.runtime.RuntimeCompatibility;
import com.minecraft.launcher.core.server.ServerProfile;
import com.minecraft.launcher.core.server.ServerRepository;
import com.minecraft.launcher.core.server.ServerInstallCoordinator;
import com.minecraft.launcher.core.server.EulaManager;
import com.minecraft.launcher.core.server.ServerStorage;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "launcher_preferences";
    private static final String DARK = "dark_theme";
    private static final int PICK_ADDON = 4102;
    private boolean dark;
    private LinearLayout content;
    private ServerProfile importTarget;
    private boolean importingResourcePack;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private ServerRepository serverRepository;
    private ServerStorage serverStorage;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        dark = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(DARK, false);
        serverRepository = new ServerRepository(this);
        serverStorage = new ServerStorage(this);
        render("Главная");
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        io.shutdown();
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
        root.setPadding(dp(18), dp(12), dp(18), dp(8));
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

        TextView title = label(page, 27, true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(12);
        titleParams.bottomMargin = dp(10);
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
            button.setTextSize(8);
            button.setText(item.equals("Дополнения") ? "Add-ons" : item);
            button.setOnClickListener(v -> render(item));
            navigation.addView(button, new LinearLayout.LayoutParams(0, dp(50), 1));
        }
        root.addView(navigation);
        setContentView(root);
    }

    private void populate(String page) {
        switch (page) {
            case "Главная":
                card("Добро пожаловать", "Управляйте серверами Minecraft Java Edition и совместимыми Bedrock-движками с телефона.");
                card("Мои серверы", serverRepository.all().size() + " серверных профилей сохранено на устройстве.");
                action("Открыть серверы", () -> render("Серверы"));
                card("Бета-версия", "0.1.0-beta · Исходный проект. APK ещё не собирался.");
                break;
            case "Серверы":
                card("Мои серверы", "Каждый профиль получает отдельные миры, настройки, плагины, моды, resource packs и behavior packs.");
                action("＋ Создать сервер", this::showCreateServerDialog);
                List<ServerProfile> profiles = serverRepository.all();
                if (profiles.isEmpty()) card("Пока пусто", "Создайте первый серверный профиль. Установка ядра будет следующим действием.");
                for (ServerProfile profile : profiles) {
                    card(profile.name, profile.engineId + " · Minecraft " + profile.minecraftVersion + "\n" + profile.dataDirectory);
                    action("Установить ядро · " + profile.name, () -> installServerCore(profile));
                    action("Импортировать add-on · " + profile.name, () -> importAddonFor(profile));
                    action("Прочитать и принять Minecraft EULA", () -> confirmEula(profile));
                    action("Удалить профиль «" + profile.name + "»", () -> confirmDelete(profile));
                }
                break;
            case "Загрузки":
                card("Каталог движков", "Java: Vanilla, Spigot/Bukkit, Paper, Purpur, Folia, Fabric, Forge, NeoForge, Quilt. Bedrock: совместимые движки при подтверждённой поддержке Android.");
                card("Проверка Runtime", "Runtime подбирается по ABI и требованиям Minecraft. Само наличие Java-версии не гарантирует Android/Bionic-совместимость.");
                action("Проверить совместимость Java 21", () -> {
                    RuntimeCompatibility.Result result = RuntimeCompatibility.assess("1.21.x", 21);
                    new AlertDialog.Builder(this).setTitle("Проверка устройства")
                            .setMessage(result.explanation).setPositiveButton("ОК", null).show();
                });
                card("Загрузчик", "HTTPS, временный .part-файл и проверка SHA-1/SHA-256 реализованы в сервисном модуле. Каталог конкретных сборок и проверка издательских метаданных ещё требуют подключения.");
                break;
            case "Дополнения":
                card("Modrinth", "Поиск проектов и установка подходящих файлов без пользовательского API-ключа. Совместимость проверяется по версии Minecraft и загрузчику.");
                card("CurseForge", "Официальный каталог Minecraft. Для поиска и загрузки нужен одобренный CurseForge API key; он хранится зашифрованным через Android Keystore.");
                action("Найти мод или плагин на Modrinth", this::showModrinthSearch);
                action("Найти мод или плагин на CurseForge", () -> startActivity(new Intent(this, CurseForgeActivity.class)));
                action("Импортировать дополнение в сервер", this::chooseAddonTarget);
                card("Marketplace", "Эксперимент: можно попробовать выбрать через системный файловый диалог уже экспортированный и доступный файл. Автоматическое сканирование закрытой библиотеки Minecraft и обход DRM не выполняются.");
                action("Попробовать импорт Marketplace-файла", this::chooseAddonTarget);
                break;
            case "Ресурсы":
                card("Мониторинг", "Получение RAM, CPU и термального статуса доступно отдельным сервисом. Показатели температуры зависят от Android и производителя.");
                action("Снять показатели устройства", this::showResourceSnapshot);
                card("Защита от перегрузки", "Политика допуска блокирует новые запуски при недостатке ресурсов; она не завершает работающие серверы автоматически.");
                break;
            default:
                card("Внешний вид", "Светлая и тёмная темы. Переключатель находится в верхней части экрана.");
                card("О приложении", "Minecraft Android Launcher BETA · Android / Java.");
                card("Безопасность", "Пароли Microsoft не запрашиваются и не сохраняются. Импорт файлов выполняется через системный выбор документов.");
        }
    }

    private void showModrinthSearch() {
        List<ServerProfile> profiles=serverRepository.all();
        if(profiles.isEmpty()) {
            Toast.makeText(this,"Сначала создай серверный профиль",Toast.LENGTH_LONG).show(); return;
        }
        String[] names=new String[profiles.size()];
        for(int i=0;i<profiles.size();i++) names[i]=profiles.get(i).name+" · "+profiles.get(i).minecraftVersion;
        new AlertDialog.Builder(this).setTitle("Для какого сервера искать?")
                .setItems(names,(dialog,index)->promptModrinthQuery(profiles.get(index))).show();
    }

    private void promptModrinthQuery(ServerProfile profile) {
        EditText query=new EditText(this); query.setHint("Например: WorldEdit, Sodium, minimap");
        new AlertDialog.Builder(this).setTitle("Поиск на Modrinth").setView(query)
                .setNegativeButton("Отмена",null)
                .setPositiveButton("Найти",(dialog,which)->{
                    String term=query.getText().toString().trim();
                    if(term.isEmpty()) return;
                    Toast.makeText(this,"Ищу на Modrinth…",Toast.LENGTH_SHORT).show();
                    io.execute(()->{
                        try {
                            List<ProjectCatalog.Project> results=ProjectCatalog.search(term,null,profile.minecraftVersion,profile.engineId);
                            java.util.ArrayList<ProjectCatalog.Project> installable=new java.util.ArrayList<>();
                            for(ProjectCatalog.Project p:results) {
                                if("mod".equals(p.projectType)||"plugin".equals(p.projectType)
                                        ||"resourcepack".equals(p.projectType)||"datapack".equals(p.projectType))
                                    installable.add(p);
                            }
                            runOnUiThread(()->{
                                if(installable.isEmpty()) {
                                    Toast.makeText(this,"Совместимые проекты не найдены",Toast.LENGTH_LONG).show(); return;
                                }
                                int count=Math.min(installable.size(),12);
                                String[] labels=new String[count];
                                for(int i=0;i<count;i++) labels[i]=installable.get(i).title+" · "+installable.get(i).projectType;
                                new AlertDialog.Builder(this).setTitle("Результаты Modrinth")
                                        .setItems(labels,(d,selected)->installModrinthProject(installable.get(selected),profile))
                                        .setNegativeButton("Закрыть",null).show();
                            });
                        } catch(Exception e) {
                            runOnUiThread(()->Toast.makeText(this,"Ошибка Modrinth: "+e.getMessage(),Toast.LENGTH_LONG).show());
                        }
                    });
                }).show();
    }

    private void installModrinthProject(ProjectCatalog.Project project,ServerProfile profile) {
        Toast.makeText(this,"Проверяю совместимые версии…",Toast.LENGTH_SHORT).show();
        io.execute(()->{
            try {
                File saved=ModrinthInstaller.install(project.id,profile,project.projectType,serverStorage.directory(profile));
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Дополнение установлено")
                        .setMessage(project.title+"\\n"+saved.getAbsolutePath())
                        .setPositiveButton("ОК",null).show());
            } catch(Exception e) {
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Не удалось установить")
                        .setMessage(e.getMessage()).setPositiveButton("ОК",null).show());
            }
        });
    }

    private void showCreateServerDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText name = new EditText(this); name.setHint("Название сервера");
        Spinner engine = new Spinner(this);
        java.util.ArrayList<String> engineIds = new java.util.ArrayList<>();
        for (EngineCatalog.Engine item : EngineCatalog.all()) engineIds.add(item.id);
        engine.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, engineIds));
        EditText version = new EditText(this); version.setHint("Версия Minecraft, например 1.21.4");
        form.addView(name); form.addView(engine); form.addView(version);
        new AlertDialog.Builder(this).setTitle("Новый серверный профиль").setView(form)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Создать", (dialog, which) -> {
                    String n=name.getText().toString().trim();
                    String e=String.valueOf(engine.getSelectedItem()).trim().toLowerCase();
                    String v=version.getText().toString().trim();
                    if(n.isEmpty() || e.isEmpty() || v.isEmpty()) {
                        Toast.makeText(this,"Заполни все поля",Toast.LENGTH_SHORT).show(); return;
                    }
                    try {
                        ServerProfile profile=serverRepository.create(n,e,v,new File(getFilesDir(),"servers").getAbsolutePath());
                        serverStorage.createLayout(profile);
                        Toast.makeText(this,"Профиль создан",Toast.LENGTH_SHORT).show();
                        render("Серверы");
                    } catch(Exception ex) {
                        Toast.makeText(this,"Ошибка: "+ex.getMessage(),Toast.LENGTH_LONG).show();
                    }
                }).show();
    }

    private void installServerCore(ServerProfile profile) {
        new AlertDialog.Builder(this).setTitle("Установить серверное ядро?")
                .setMessage("Источник будет выбран по типу ядра: официальный Mojang, PaperMC или Purpur. Загрузка выполняется в папку этого сервера.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Установить", (d,w) -> {
                    Toast.makeText(this, "Загрузка началась…", Toast.LENGTH_SHORT).show();
                    io.execute(() -> {
                        try {
                            ServerInstallCoordinator.Result result = ServerInstallCoordinator.install(
                                    profile, serverStorage.directory(profile));
                            runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Ядро загружено")
                                    .setMessage(result.message + "\\n" + result.jar.getAbsolutePath())
                                    .setPositiveButton("ОК", null).show());
                        } catch (Exception e) {
                            runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Не удалось установить ядро")
                                    .setMessage(e.getMessage()).setPositiveButton("ОК", null).show());
                        }
                    });
                }).show();
    }

    private void importAddonFor(ServerProfile profile) {
        importTarget = profile;
        new AlertDialog.Builder(this).setTitle("Тип дополнения")
                .setItems(new String[]{"Resource pack", "Behavior pack"}, (dialog,index) -> {
                    importingResourcePack = index == 0;
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    startActivityForResult(intent, PICK_ADDON);
                }).show();
    }

    private void confirmEula(ServerProfile profile) {
        new AlertDialog.Builder(this).setTitle("Minecraft End User License Agreement")
                .setMessage("Перед запуском Java-сервера необходимо прочитать официальное соглашение Minecraft и самостоятельно подтвердить согласие. Открой официальный текст EULA: https://aka.ms/MinecraftEULA\\n\\nПодтверждение запишет eula=true только для этого серверного профиля.")
                .setNegativeButton("Не согласен", null)
                .setPositiveButton("Я прочитал и согласен", (dialog,which) -> {
                    try {
                        EulaManager.recordConsent(serverStorage.directory(profile),true);
                        Toast.makeText(this,"Согласие сохранено для этого сервера",Toast.LENGTH_LONG).show();
                    } catch(Exception e) {
                        Toast.makeText(this,"Не удалось сохранить: "+e.getMessage(),Toast.LENGTH_LONG).show();
                    }
                }).show();
    }

    private void confirmDelete(ServerProfile profile) {
        new AlertDialog.Builder(this).setTitle("Удалить профиль?")
                .setMessage("Будут удалены профиль и все его локальные данные: "+profile.name)
                .setNegativeButton("Отмена",null)
                .setPositiveButton("Удалить",(d,w)->{
                    if (!serverStorage.delete(profile)) {
                        Toast.makeText(this,"Не удалось полностью удалить данные сервера. Профиль сохранён.",Toast.LENGTH_LONG).show();
                        return;
                    }
                    serverRepository.delete(profile.id);
                    render("Серверы");
                }).show();
    }

    private void chooseAddonTarget() {
        List<ServerProfile> profiles=serverRepository.all();
        if(profiles.isEmpty()) {
            Toast.makeText(this,"Сначала создай серверный профиль",Toast.LENGTH_LONG).show(); return;
        }
        String[] names=new String[profiles.size()];
        for(int i=0;i<profiles.size();i++) names[i]=profiles.get(i).name+" ("+profiles.get(i).engineId+")";
        new AlertDialog.Builder(this).setTitle("Выбери сервер")
                .setItems(names,(d,which)->{
                    importTarget=profiles.get(which);
                    new AlertDialog.Builder(this).setTitle("Тип дополнения")
                            .setItems(new String[]{"Resource pack","Behavior pack"},(dialog,index)->{
                                importingResourcePack=index==0;
                                Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                intent.addCategory(Intent.CATEGORY_OPENABLE);
                                intent.setType("*/*");
                                intent.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/zip","application/octet-stream"});
                                startActivityForResult(intent,PICK_ADDON);
                            }).show();
                }).show();
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_ADDON && resultCode==RESULT_OK && data!=null && data.getData()!=null && importTarget!=null) {
            Uri uri=data.getData();
            io.execute(()->{
                try {
                    File saved=AddonImporter.importFile(getContentResolver(),uri,serverStorage.directory(importTarget),importingResourcePack);
                    runOnUiThread(()->Toast.makeText(this,"Импортировано: "+saved.getName(),Toast.LENGTH_LONG).show());
                } catch(Exception e) {
                    runOnUiThread(()->Toast.makeText(this,"Не удалось импортировать: "+e.getMessage(),Toast.LENGTH_LONG).show());
                }
            });
        }
    }

    private void showResourceSnapshot() {
        Toast.makeText(this,"Считываю показатели…",Toast.LENGTH_SHORT).show();
        io.execute(()->{
            DeviceResourceMonitor.Snapshot s=DeviceResourceMonitor.read(this);
            String ram=String.format(java.util.Locale.US,"%.0f / %.0f MiB свободно / всего",
                    s.availableRamBytes/1048576.0,s.totalRamBytes/1048576.0);
            String cpu=s.cpuBusyPercent<0?"недоступно":String.format(java.util.Locale.US,"%.1f%%",s.cpuBusyPercent);
            String report="RAM: "+ram+"\nCPU: "+cpu+"\nThermal status: "+s.thermalStatus;
            runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Ресурсы устройства")
                    .setMessage(report).setPositiveButton("ОК",null).show());
        });
    }

    private void card(String heading, String body) {
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15),dp(14),dp(15),dp(14)); card.setBackgroundColor(panel());
        card.addView(label(heading,16,true));
        TextView description=label(body,13,false); description.setTextColor(muted());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(6);
        card.addView(description,p);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(10);
        content.addView(card,lp);
    }

    private void action(String title,Runnable runnable) {
        Button b=new Button(this); b.setAllCaps(false); b.setText(title); b.setOnClickListener(v->runnable.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(10);
        content.addView(b,p);
    }

    private int dp(int value) {
        return (int)(value*getResources().getDisplayMetrics().density+0.5f);
    }
}
