package com.nova.shaky.history;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {CommandEntity.class}, version = 1, exportSchema = false)
public abstract class CommandDatabase extends RoomDatabase {

    private static volatile CommandDatabase instance;

    public abstract CommandDao commandDao();

    public static CommandDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (CommandDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                        context.getApplicationContext(),
                        CommandDatabase.class,
                        "shaky_assistant_db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return instance;
    }
}
