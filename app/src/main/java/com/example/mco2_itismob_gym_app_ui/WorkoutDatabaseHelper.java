package com.example.mco2_itismob_gym_app_ui;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class WorkoutDatabaseHelper extends SQLiteOpenHelper
{
    private static final String DATABASE_NAME = "spotter_workouts.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_WORKOUT_ENTRIES = "workout_entries";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_USER_ID = "user_id";
    public static final String COLUMN_SESSION_ID = "session_id";
    public static final String COLUMN_COMPLETED_AT = "completed_at";
    public static final String COLUMN_EXERCISE_NAME = "exercise_name";
    public static final String COLUMN_SETS = "sets";
    public static final String COLUMN_REPS = "reps";
    public static final String COLUMN_WEIGHT = "weight";

    private static final String CREATE_WORKOUT_ENTRIES =
            "CREATE TABLE " + TABLE_WORKOUT_ENTRIES + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_USER_ID + " TEXT NOT NULL, " +
                    COLUMN_SESSION_ID + " INTEGER NOT NULL, " +
                    COLUMN_COMPLETED_AT + " INTEGER NOT NULL, " +
                    COLUMN_EXERCISE_NAME + " TEXT NOT NULL, " +
                    COLUMN_SETS + " INTEGER NOT NULL, " +
                    COLUMN_REPS + " INTEGER NOT NULL, " +
                    COLUMN_WEIGHT + " TEXT)";

    public WorkoutDatabaseHelper(Context context)
    {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase database)
    {
        database.execSQL(CREATE_WORKOUT_ENTRIES);
        database.execSQL("CREATE INDEX idx_workout_user_session ON " +
                TABLE_WORKOUT_ENTRIES + " (" + COLUMN_USER_ID + ", " +
                COLUMN_SESSION_ID + ", " + COLUMN_COMPLETED_AT + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion)
    {
        database.execSQL("DROP TABLE IF EXISTS " + TABLE_WORKOUT_ENTRIES);
        onCreate(database);
    }

    public void insertWorkout(String userId, long sessionId, long completedAt,
                              List<WorkoutEntry> entries)
    {
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();

        try
        {
            for (WorkoutEntry entry : entries)
            {
                ContentValues values = new ContentValues();
                values.put(COLUMN_USER_ID, userId);
                values.put(COLUMN_SESSION_ID, sessionId);
                values.put(COLUMN_COMPLETED_AT, completedAt);
                values.put(COLUMN_EXERCISE_NAME, entry.exerciseName);
                values.put(COLUMN_SETS, entry.sets);
                values.put(COLUMN_REPS, entry.reps);
                values.put(COLUMN_WEIGHT, entry.weight);
                database.insertOrThrow(TABLE_WORKOUT_ENTRIES, null, values);
            }

            database.setTransactionSuccessful();
        }
        
        finally
        {
            database.endTransaction();
        }
    }

    public List<WorkoutSession> getWorkoutSessions(String userId)
    {
        List<WorkoutSession> sessions = new ArrayList<>();

        SQLiteDatabase database = getReadableDatabase();
        Cursor cursor = database.query(
                TABLE_WORKOUT_ENTRIES,
                null,
                COLUMN_USER_ID + " = ?",
                new String[]{userId},
                null,
                null,
                COLUMN_COMPLETED_AT + " DESC, " + COLUMN_SESSION_ID + " DESC, " + COLUMN_ID + " ASC");

        WorkoutSession currentSession = null;
        long currentSessionId = -1;

        try
        {
            while (cursor.moveToNext())
            {
                long sessionId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SESSION_ID));

                if (sessionId != currentSessionId)
                {
                    currentSessionId = sessionId;
                    currentSession = new WorkoutSession(
                            sessionId,
                            cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_COMPLETED_AT)));
                    sessions.add(currentSession);
                }

                currentSession.entries.add(new WorkoutEntry(
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EXERCISE_NAME)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_SETS)),
                        cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_REPS)),
                        cursor.isNull(cursor.getColumnIndexOrThrow(COLUMN_WEIGHT))
                                ? null
                                : cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_WEIGHT))));
            }
        }
        finally
        {
            cursor.close();
        }

        return sessions;
    }

    public static class WorkoutEntry
    {
        public final String exerciseName;
        public final int sets;
        public final int reps;
        public final String weight;

        public WorkoutEntry(String exerciseName, int sets, int reps, String weight)
        {
            this.exerciseName = exerciseName;
            this.sets = sets;
            this.reps = reps;
            this.weight = weight;
        }
    }

    public static class WorkoutSession
    {
        public final long sessionId;
        public final long completedAt;
        public final List<WorkoutEntry> entries = new ArrayList<>();

        public WorkoutSession(long sessionId, long completedAt)
        {
            this.sessionId = sessionId;
            this.completedAt = completedAt;
        }
    }
}
