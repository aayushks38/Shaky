package com.nova.shaky.history;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CommandHistoryRepository {

    private final CommandDao commandDao;
    private final ExecutorService executorService;

    public CommandHistoryRepository(Context context) {
        CommandDatabase db = CommandDatabase.getInstance(context);
        this.commandDao = db.commandDao();
        this.executorService = Executors.newSingleThreadExecutor();
    }

    public LiveData<List<CommandEntity>> getAllRecentCommands() {
        return commandDao.getAllRecentCommands();
    }

    public LiveData<List<CommandEntity>> getRecentAppsOpened() {
        return commandDao.getRecentAppsOpened();
    }

    public void insertCommand(CommandEntity entity) {
        executorService.execute(() -> commandDao.insertCommand(entity));
    }

    public void clearAllHistory() {
        executorService.execute(commandDao::clearAllHistory);
    }
}
