package com.example.playinkodi;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.playinkodi.database.MyDatabaseHelper;
import com.example.playinkodi.history.HistoryAdapter;
import com.example.playinkodi.history.HistoryItem;

import java.util.List;

public class HistoryActivity extends AppCompatActivity implements HistoryAdapter.OnItemActionListener {

    private MyDatabaseHelper dbHelper;
    private List<HistoryItem> historyList;
    private HistoryAdapter adapter;
    private View emptyText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(R.string.history);
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new MyDatabaseHelper(this);
        historyList = dbHelper.getHistory();
        adapter = new HistoryAdapter(historyList, this);
        emptyText = findViewById(R.id.history_empty);

        RecyclerView recyclerView = findViewById(R.id.history_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        recyclerView.setAdapter(adapter);
        updateEmptyState();
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_history, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.clear_history).setVisible(!historyList.isEmpty());
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.clear_history) {
            new AlertDialog.Builder(this)
                .setMessage(R.string.clear_history_confirm)
                .setPositiveButton(R.string.clear_history, (dialog, which) -> clearHistory())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onDelete(int position) {
        dbHelper.deleteHistoryItem(historyList.get(position).getId());
        historyList.remove(position);
        adapter.notifyItemRemoved(position);
        updateEmptyState();
    }

    @Override
    public void onClick(int position) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("url", historyList.get(position).getUrl());
        startActivity(intent);
    }

    private void clearHistory() {
        int count = historyList.size();
        dbHelper.clearHistory();
        historyList.clear();
        adapter.notifyItemRangeRemoved(0, count);
        updateEmptyState();
    }

    private void updateEmptyState() {
        emptyText.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
        invalidateOptionsMenu();
    }
}
