package com.nova.shaky.history;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CommandDao {

    @Insert
    void insertCommand(CommandEntity command);

    @Query("SELECT * FROM commands_history ORDER BY timestamp DESC LIMIT 50")
    LiveData<List<CommandEntity>> getAllRecentCommands();

    @Query("SELECT * FROM commands_history WHERE resultType = 'SUCCESS' ORDER BY timestamp DESC LIMIT 10")
    LiveData<List<CommandEntity>> getRecentAppsOpened();

    @Query("DELETE FROM commands_history")
    void clearAllHistory();
}
