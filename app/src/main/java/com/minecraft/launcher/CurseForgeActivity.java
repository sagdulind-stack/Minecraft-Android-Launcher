package com.minecraft.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import com.minecraft.launcher.core.addons.CurseForgeCatalog;
import com.minecraft.launcher.core.addons.CurseForgeKeyStore;
import com.minecraft.launcher.core.server.ServerProfile;
import com.minecraft.launcher.core.server.ServerRepository;
import com.minecraft.launcher.core.server.ServerStorage;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Standalone CurseForge screen; uses the official API and a user-supplied approved key. */
public class CurseForgeActivity extends Activity {
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private Spinner servers;
    private EditText apiKeyInput;
    private EditText queryInput;
    private TextView status;
    private List<ServerProfile> profiles;
    private String apiKey;
    private ServerStorage storage;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        storage = new ServerStorage(this);
        profiles = new ServerRepository(this).all();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(18 * getResources().getDisplayMetrics().density + 0.5f);
        root.setPadding(pad,pad,pad,pad);
        root.setFocusableInTouchMode(true);

        TextView title = new TextView(this);
        title.setText("CurseForge · Minecraft");
        title.setTextSize(23);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView note = new TextView(this);
        note.setText("Для официального API нужен одобренный CurseForge API key. Ключ выдаётся после заявки разработчика; это не ключ Microsoft и не пароль аккаунта. Он будет сохранён в Android Keystore зашифрованным.");
        note.setTextSize(13);
        root.addView(note);

        apiKeyInput = new EditText(this);
        apiKeyInput.setSingleLine(true);
        apiKeyInput.setHint("CurseForge API key");
        apiKeyInput.setInputType(129);
        root.addView(apiKeyInput, new LinearLayout.LayoutParams(-1,-2));
        Button save = new Button(this);
        save.setText("Сохранить API key");
        save.setOnClickListener(v -> saveKey());
        root.addView(save);
        Button getKey = new Button(this);
        getKey.setText("Открыть портал CurseForge API");
        getKey.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://console.curseforge.com/"))));
        root.addView(getKey);
        Button clearKey = new Button(this);
        clearKey.setText("Удалить сохранённый API key");
        clearKey.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Удалить ключ?")
                .setMessage("Сохранённый ключ CurseForge будет удалён с устройства.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog,which) -> {
                    CurseForgeKeyStore.clear(this);
                    apiKey = null;
                    status.setText("API key удалён.");
                    toast("Ключ удалён");
                }).show());
        root.addView(clearKey);

        servers = new Spinner(this);
        String[] names = new String[profiles.size()];
        for (int i=0;i<profiles.size();i++) names[i]=profiles.get(i).name+" · "+profiles.get(i).engineId+" · "+profiles.get(i).minecraftVersion;
        servers.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        root.addView(servers);

        queryInput = new EditText(this);
        queryInput.setSingleLine(true);
        queryInput.setHint("Название мода или плагина");
        root.addView(queryInput);
        Button search = new Button(this);
        search.setText("Искать на CurseForge");
        search.setOnClickListener(v -> search());
        root.addView(search);

        status = new TextView(this);
        status.setTextSize(13);
        root.addView(status);
        Button back = new Button(this);
        back.setText("Назад");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
        if (profiles.isEmpty()) {
            search.setEnabled(false);
            status.setText("Сначала создайте Java-серверный профиль.");
        } else status.setText("Готово к поиску.");
        try { apiKey = CurseForgeKeyStore.load(this); }
        catch (Exception e) { status.setText("Не удалось прочитать сохранённый ключ: "+e.getMessage()); }
    }

    private ServerProfile selectedProfile() {
        int index = servers.getSelectedItemPosition();
        return index >= 0 && index < profiles.size() ? profiles.get(index) : null;
    }

    private void saveKey() {
        String value = apiKeyInput.getText().toString().trim();
        if (value.isEmpty()) { toast("Вставьте одобренный API key"); return; }
        try {
            CurseForgeKeyStore.save(this, value);
            apiKey = value;
            apiKeyInput.setText("");
            status.setText("API key сохранён в зашифрованном виде.");
            toast("Ключ сохранён");
        } catch (Exception e) { toast("Не удалось сохранить ключ: "+e.getMessage()); }
    }

    private void search() {
        ServerProfile profile = selectedProfile();
        String query = queryInput.getText().toString().trim();
        if (profile == null) { toast("Сначала создайте сервер"); return; }
        if (apiKey == null || apiKey.isEmpty()) { toast("Сначала сохраните одобренный CurseForge API key"); return; }
        if (query.isEmpty()) { toast("Введите название"); return; }
        status.setText("Поиск…");
        io.execute(() -> {
            try {
                List<CurseForgeCatalog.Mod> mods = CurseForgeCatalog.search(query, profile, apiKey);
                runOnUiThread(() -> showMods(mods, profile));
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Ошибка поиска: "+e.getMessage()));
            }
        });
    }

    private void showMods(List<CurseForgeCatalog.Mod> mods, ServerProfile profile) {
        if (mods.isEmpty()) { status.setText("Ничего не найдено для выбранной версии и типа сервера."); return; }
        CurseForgeCatalog.Mod[] items = mods.toArray(new CurseForgeCatalog.Mod[0]);
        String[] labels = new String[items.length];
        for (int i=0;i<items.length;i++) labels[i]=items[i].toString();
        new AlertDialog.Builder(this).setTitle("Проекты CurseForge")
                .setItems(labels,(d,which)->showFiles(items[which],profile))
                .setNegativeButton("Закрыть",null).show();
        status.setText("Найдено проектов: "+items.length);
    }

    private void showFiles(CurseForgeCatalog.Mod mod, ServerProfile profile) {
        status.setText("Проверка файлов и совместимости…");
        io.execute(() -> {
            try {
                List<CurseForgeCatalog.ModFile> files = CurseForgeCatalog.compatibleFiles(mod.id, profile, apiKey);
                runOnUiThread(() -> {
                    if (files.isEmpty()) { status.setText("Нет файлов с точной версией Minecraft и SHA-1."); return; }
                    CurseForgeCatalog.ModFile[] items=files.toArray(new CurseForgeCatalog.ModFile[0]);
                    String[] labels=new String[items.length];
                    for(int i=0;i<items.length;i++) labels[i]=items[i].displayName+" · "+items[i].fileName;
                    new AlertDialog.Builder(this).setTitle("Совместимые файлы: "+mod.name)
                            .setItems(labels,(d,index)->install(items[index],profile))
                            .setNegativeButton("Отмена",null).show();
                });
            } catch(Exception e) { runOnUiThread(()->status.setText("Ошибка списка файлов: "+e.getMessage())); }
        });
    }

    private void install(CurseForgeCatalog.ModFile file, ServerProfile profile) {
        status.setText("Загрузка и проверка SHA-1…");
        io.execute(() -> {
            try {
                File saved=CurseForgeCatalog.install(file,profile,storage.directory(profile),apiKey);
                runOnUiThread(() -> status.setText("Установлено и проверено: "+saved.getAbsolutePath()));
            } catch(Exception e) { runOnUiThread(() -> status.setText("Ошибка установки: "+e.getMessage())); }
        });
    }

    private void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }
    @Override protected void onDestroy() { super.onDestroy(); io.shutdownNow(); }
}
