package com.example.taskmanagerapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanagerapp.data.api.ApiClient;
import com.example.taskmanagerapp.data.api.TaskApi;
import com.example.taskmanagerapp.data.dto.ProfileDto;
import com.example.taskmanagerapp.data.repo.ProfileRepository;
import com.example.taskmanagerapp.data.session.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class MainActivity extends AppCompatActivity {

    private static final int ID_TASKS = 100;
    private static final int ID_FILES = 101;
    private static final int ID_TOOLS = 102;
    private static final int ID_REPORTS = 103;

    private static final int ID_TOOL_KANBAN = 201;
    private static final int ID_TOOL_CALENDAR = 202;
    private static final int ID_TOOL_STATS = 203;

    private static final int ID_PROFILE = 300;

    private DrawerLayout drawerLayout;
    private MaterialToolbar toolbar;
    private RecyclerView drawerRecycler;
    private DrawerAdapter drawerAdapter;

    private TextView tvUserName;

    private SessionManager sessionManager;
    private ProfileRepository profileRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        if (!sessionManager.hasCredentials()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        drawerLayout = findViewById(R.id.drawerLayout);
        toolbar = findViewById(R.id.toolbar);
        drawerRecycler = findViewById(R.id.drawerRecycler);
        tvUserName = findViewById(R.id.tvUserName);

        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                toolbar,
                R.string.open_drawer,
                R.string.close_drawer
        );

        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        drawerRecycler.setLayoutManager(new LinearLayoutManager(this));

        List<DrawerItem> items = buildDrawerMenu();

        drawerAdapter = new DrawerAdapter(items, new DrawerAdapter.Listener() {
            @Override
            public void onParentClick(DrawerItem item, int pos) {
                if (item.id == ID_TOOLS) {
                    drawerAdapter.toggleParentExpand(item);
                    return;
                }
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(item.id);
            }

            @Override
            public void onChildClick(DrawerItem item) {
                drawerLayout.closeDrawer(GravityCompat.START);
                openScreen(item.id);
            }
        });

        drawerRecycler.setAdapter(drawerAdapter);

        findViewById(R.id.footerProfile).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            openScreen(ID_PROFILE);
        });

        initApi();
        loadProfile();

        if (savedInstanceState == null) {
            openScreen(ID_TASKS);
        }
    }

    private void initApi() {
        String login = sessionManager.getLogin();
        String pass = sessionManager.getPassword();

        Retrofit retrofit = ApiClient.getRetrofit(login, pass);
        TaskApi api = retrofit.create(TaskApi.class);
        profileRepository = new ProfileRepository(api);
    }

    private void loadProfile() {
        if (profileRepository == null) return;

        profileRepository.loadProfile().enqueue(new Callback<ProfileDto>() {
            @Override
            public void onResponse(Call<ProfileDto> call, Response<ProfileDto> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    tvUserName.setText("Ошибка профиля: " + response.code());
                    return;
                }

                ProfileDto p = response.body();

                String name = p.name != null ? p.name : "Без имени";
                String email = p.email != null ? p.email : "";

                tvUserName.setText(name + " • " + email);
            }

            @Override
            public void onFailure(Call<ProfileDto> call, Throwable t) {
                tvUserName.setText("Сеть недоступна");
            }
        });
    }

    private List<DrawerItem> buildDrawerMenu() {
        DrawerItem tools = new DrawerItem(
                ID_TOOLS,
                "Инструменты",
                android.R.drawable.ic_menu_manage,
                Arrays.asList(
                        new DrawerItem(ID_TOOL_KANBAN, "Канбан"),
                        new DrawerItem(ID_TOOL_CALENDAR, "Календарь"),
                        new DrawerItem(ID_TOOL_STATS, "Статистика")
                )
        );

        ArrayList<DrawerItem> list = new ArrayList<>();

        list.add(new DrawerItem(ID_TASKS, "Задачи", android.R.drawable.ic_menu_agenda, new ArrayList<>()));
        list.add(new DrawerItem(ID_FILES, "Файлы", android.R.drawable.ic_menu_upload, new ArrayList<>()));
        list.add(tools);
        list.add(new DrawerItem(ID_REPORTS, "Отчёты", android.R.drawable.ic_menu_info_details, new ArrayList<>()));

        return list;
    }

    private void openScreen(int id) {

        if (drawerAdapter != null) {
            drawerAdapter.setSelectedId(id);
        }

        if (id == ID_TASKS) {
            toolbar.setTitle("Задачи");
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new TasksFragment())
                    .commit();
            return;
        }

        if (id == ID_FILES) {
            toolbar.setTitle("Файлы");
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new FilesFragment())
                    .commit();
            return;
        }

        if (id == ID_REPORTS) {
            toolbar.setTitle("Отчёты");
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new ReportsFragment())
                    .commit();
            return;
        }

        if (id == ID_TOOL_KANBAN) {
            toolbar.setTitle("Канбан");
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new KanbanFragment())
                    .commit();
            return;
        }

        if (id == ID_TOOL_CALENDAR) {
            toolbar.setTitle("Календарь");
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new CalendarFragment())
                    .commit();
            return;
        }

        if (id == ID_TOOL_STATS) {
            toolbar.setTitle("Статистика");
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new StatsFragment())
                    .commit();
            return;
        }

        if (id == ID_PROFILE) {
            toolbar.setTitle("Профиль");
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new ProfileFragment())
                    .commit();
        }
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
            return;
        }
        super.onBackPressed();
    }

    public void setToolbarTitle(String title) {
        if (toolbar != null) {
            toolbar.setTitle(title);
        }
    }
}