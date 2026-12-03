package com.example.mco2_itismob_gym_app_ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int START = 0;
    private static final int SELECTION = 1;
    private static final int LOGGING = 2;
    private static final int SUMMARY = 3;
    private static final int GYM_FINDER = 4;

    private final int[] checkboxIds =
            {
                    R.id.exerciseBenchPress, R.id.exercisePushUp,
                    R.id.exerciseLatPulldown, R.id.exerciseSeatedRow,
                    R.id.exerciseSquat, R.id.exerciseLegPress,
                    R.id.exerciseBicepCurl, R.id.exerciseTricepPushdown
            };

    private final int[] rowIds =
            {
                    R.id.logBenchPress, R.id.logPushUp,
                    R.id.logLatPulldown, R.id.logSeatedRow,
                    R.id.logSquat, R.id.logLegPress,
                    R.id.logBicepCurl, R.id.logTricepPushdown
            };

    private final int[] exerciseNameIds =
            {
                    R.string.bench_press, R.string.push_up,
                    R.string.lat_pulldown, R.string.seated_row,
                    R.string.squat, R.string.leg_press,
                    R.string.bicep_curl, R.string.tricep_pushdown
            };

    private final boolean[] selected = new boolean[checkboxIds.length];
    private final String[][] entries = new String[checkboxIds.length][3];

    private int currentScreen = START;
    private OnBackPressedCallback backCallback;
    private WorkoutDatabaseHelper workoutDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        workoutDatabase = new WorkoutDatabaseHelper(this);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        BottomNavigationView navigation = findViewById(R.id.bottomNavigationView);
        navigation.setSelectedItemId(R.id.nav_workout);
        navigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_workout)
            {
                showWorkoutTab();
                return true;
            }

            if (item.getItemId() == R.id.nav_history)
            {
                if (currentScreen == LOGGING)
                {
                    saveEntries();
                }

                showHistory();
                return true;
            }

            if (item.getItemId() == R.id.nav_gym_finder)
            {
                if (currentScreen == LOGGING)
                {
                    saveEntries();
                }

                showGymFinder();
                return true;
            }

            return false;
        });

        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed()
            {
                if (currentScreen == LOGGING)
                {
                    saveEntries();
                    showSelection();
                }
                else if (currentScreen == GYM_FINDER)
                {
                    finish();
                }
                else
                {
                    showStart();
                }
            }
        };

        getOnBackPressedDispatcher().addCallback(this, backCallback);
        showStart();
    }

    private void showWorkoutTab()
    {
        if (currentScreen == SELECTION)
        {
            showSelection();
        }
        else if (currentScreen == LOGGING)
        {
            showLogging();
        }
        else if (currentScreen == SUMMARY)
        {
            resetWorkout();
        }
        else
        {
            showStart();
        }
    }

    private void showHistory()
    {
        backCallback.setEnabled(false);
        showScreen(R.layout.screen_history);

        LinearLayout list = findViewById(R.id.historyList);
        list.removeAllViews();

        List<WorkoutDatabaseHelper.WorkoutSession> sessions =
                workoutDatabase.getWorkoutSessions(getCurrentUserId());
        findViewById(R.id.historyEmptyText).setVisibility(
                sessions.isEmpty() ? View.VISIBLE : View.GONE);

        SimpleDateFormat sessionDateFormat =
                new SimpleDateFormat("MMM d, yyyy — h:mm:ss a", Locale.getDefault());

        for (WorkoutDatabaseHelper.WorkoutSession session : sessions)
        {
            View card = getLayoutInflater().inflate(R.layout.item_history_workout, list, false);
            TextView details = card.findViewById(R.id.historyDetails);
            StringBuilder detailsText = new StringBuilder();

            for (WorkoutDatabaseHelper.WorkoutEntry entry : session.entries)
            {
                if (entry.weight == null)
                {
                    detailsText.append(getString(
                            R.string.summary_details_without_weight,
                            entry.exerciseName,
                            entry.sets,
                            entry.reps));
                }
                else
                {
                    detailsText.append(getString(
                            R.string.summary_details,
                            entry.exerciseName,
                            entry.sets,
                            entry.reps,
                            Double.parseDouble(entry.weight)));
                }
                detailsText.append('\n');
            }

            ((TextView) card.findViewById(R.id.historyDate)).setText(
                    sessionDateFormat.format(new Date(session.completedAt)));
            ((TextView) card.findViewById(R.id.historyCount)).setText(
                    getString(R.string.history_exercise_count, session.entries.size()));
            details.setText(detailsText.toString().trim());

            card.setOnClickListener(view -> details.setVisibility(
                    details.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

            list.addView(card);
        }
    }

    private void showGymFinder()
    {
        currentScreen = GYM_FINDER;
        backCallback.setEnabled(true);
        showScreen(R.layout.screen_gym_finder);
    }

    private void showStart()
    {
        currentScreen = START;
        backCallback.setEnabled(false);
        showScreen(R.layout.screen_workout_start);
        findViewById(R.id.startWorkoutButton).setOnClickListener(view -> showSelection());

        View logoutButton = findViewById(R.id.logoutButton);
        if (logoutButton != null)
        {
            logoutButton.setOnClickListener(view -> handleLogout());
        }
    }

    private void handleLogout()
    {
        FirebaseAuth.getInstance().signOut();

        getSharedPreferences("SpotterPrefs", MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showSelection()
    {
        currentScreen = SELECTION;
        backCallback.setEnabled(true);
        showScreen(R.layout.screen_exercise_selection);

        for (int i = 0; i < checkboxIds.length; i++)
        {
            CheckBox checkbox = findViewById(checkboxIds[i]);
            checkbox.setChecked(selected[i]);
            int exerciseIndex = i;
            checkbox.setOnCheckedChangeListener((button, checked) -> selected[exerciseIndex] = checked);
        }

        findViewById(R.id.selectionBackButton).setOnClickListener(view -> showStart());
        findViewById(R.id.selectionContinueButton).setOnClickListener(view -> {
            boolean hasSelection = false;
            for (boolean isSelected : selected)
            {
                hasSelection |= isSelected;
            }

            if (!hasSelection)
            {
                Toast.makeText(this, R.string.select_at_least_one_exercise, Toast.LENGTH_SHORT).show();
                return;
            }
            showLogging();
        });
    }

    private void showLogging()
    {
        currentScreen = LOGGING;
        backCallback.setEnabled(true);
        showScreen(R.layout.screen_workout_logging);

        for (int i = 0; i < rowIds.length; i++)
        {
            View row = findViewById(rowIds[i]);
            row.setVisibility(selected[i] ? View.VISIBLE : View.GONE);
            ((TextView) row.findViewById(R.id.exerciseName)).setText(exerciseNameIds[i]);
            setInput(row, R.id.inputSets, entries[i][0]);
            setInput(row, R.id.inputReps, entries[i][1]);
            setInput(row, R.id.inputWeight, entries[i][2]);
        }

        findViewById(R.id.loggingBackButton).setOnClickListener(view -> {
            saveEntries();
            showSelection();
        });
        findViewById(R.id.finishWorkoutButton).setOnClickListener(view -> finishWorkout());
    }

    private void finishWorkout()
    {
        saveEntries();
        StringBuilder summary = new StringBuilder();
        List<WorkoutDatabaseHelper.WorkoutEntry> workoutEntries = new ArrayList<>();

        for (int i = 0; i < selected.length; i++)
        {
            if (!selected[i])
            {
                continue;
            }

            if (!isPositiveInteger(entries[i][0]) || !isPositiveInteger(entries[i][1]))
            {
                Toast.makeText(this, R.string.invalid_positive_number, Toast.LENGTH_SHORT).show();
                return;
            }

            if (TextUtils.isEmpty(entries[i][2]))
            {
                summary.append(getString(R.string.summary_details_without_weight,
                        getString(exerciseNameIds[i]),
                        Integer.parseInt(entries[i][0]), Integer.parseInt(entries[i][1])));

                workoutEntries.add(new WorkoutDatabaseHelper.WorkoutEntry(
                        getString(exerciseNameIds[i]),
                        Integer.parseInt(entries[i][0]),
                        Integer.parseInt(entries[i][1]),
                        null));
            }
            else
            {
                Double weight = parseWeight(entries[i][2]);
                if (weight == null)
                {
                    Toast.makeText(this, R.string.invalid_weight, Toast.LENGTH_SHORT).show();
                    return;
                }
                summary.append(getString(R.string.summary_details, getString(exerciseNameIds[i]),
                        Integer.parseInt(entries[i][0]), Integer.parseInt(entries[i][1]), weight));

                workoutEntries.add(new WorkoutDatabaseHelper.WorkoutEntry(
                        getString(exerciseNameIds[i]),
                        Integer.parseInt(entries[i][0]),
                        Integer.parseInt(entries[i][1]),
                        String.valueOf(weight)));
            }

            summary.append('\n');
        }

        long completedAt = System.currentTimeMillis();
        long sessionId = completedAt;
        workoutDatabase.insertWorkout(getCurrentUserId(), sessionId, completedAt, workoutEntries);

        currentScreen = SUMMARY;
        backCallback.setEnabled(true);
        showScreen(R.layout.screen_workout_summary);
        String date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date());
        ((TextView) findViewById(R.id.workoutDateText)).setText(getString(R.string.workout_date, date));
        ((TextView) findViewById(R.id.workoutSummaryText)).setText(summary.toString().trim());
        findViewById(R.id.logAnotherWorkoutButton).setOnClickListener(view -> resetWorkout());
    }

    private void saveEntries()
    {
        for (int i = 0; i < rowIds.length; i++)
        {
            if (!selected[i])
            {
                continue;
            }

            View row = findViewById(rowIds[i]);
            entries[i][0] = readInput(row, R.id.inputSets);
            entries[i][1] = readInput(row, R.id.inputReps);
            entries[i][2] = readInput(row, R.id.inputWeight);
        }
    }

    private void resetWorkout()
    {
        for (int i = 0; i < selected.length; i++)
        {
            selected[i] = false;
            entries[i] = new String[3];
        }

        showStart();
    }

    private void showScreen(int layoutId)
    {
        ViewGroup container = findViewById(R.id.fragmentContainer);
        container.setVisibility(View.VISIBLE);
        container.removeAllViews();
        getLayoutInflater().inflate(layoutId, container, true);
    }

    private void setInput(View row, int inputId, String value)
    {
        ((EditText) row.findViewById(inputId)).setText(value == null ? "" : value);
    }

    private String readInput(View row, int inputId)
    {
        return ((EditText) row.findViewById(inputId)).getText().toString().trim();
    }

    private boolean isPositiveInteger(String value)
    {
        if (TextUtils.isEmpty(value))
        {
            return false;
        }

        try
        {
            return Integer.parseInt(value) > 0;
        }
        catch (NumberFormatException exception)
        {
            return false;
        }
    }

    private Double parseWeight(String value)
    {
        if (TextUtils.isEmpty(value))
        {
            return null;
        }

        try
        {
            double weight = Double.parseDouble(value);
            return Double.isFinite(weight) && weight >= 0 ? weight : null;
        }
        catch (NumberFormatException exception)
        {
            return null;
        }
    }

    private String getCurrentUserId()
    {
        SharedPreferences preferences = getSharedPreferences("SpotterPrefs", MODE_PRIVATE);
        String firebaseUid = preferences.getString("firebase_uid", null);
        if (!TextUtils.isEmpty(firebaseUid))
        {
            return firebaseUid;
        }

        String currentEmail = preferences.getString("current_user_email", null);
        return TextUtils.isEmpty(currentEmail) ? "local_user" : currentEmail;
    }
}