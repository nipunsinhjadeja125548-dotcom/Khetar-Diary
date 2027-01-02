package com.khetardiary.app.ui;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.khetardiary.app.R;
import com.khetardiary.app.data.ReminderItem;
import com.khetardiary.app.util.Bg;
import com.khetardiary.app.util.Fmt;
import com.khetardiary.app.util.HistoryBuilder;
import com.khetardiary.app.util.HistoryRow;
import com.khetardiary.app.util.ReportData;

import java.util.ArrayList;
import java.util.List;

/** Dashboard: overall totals, quick actions, upcoming reminders and recent entries. */
public class MainActivity extends BaseActivity {

    private static final int[] ACTION_ICONS = {
            R.drawable.ic_home, R.drawable.ic_sprout, R.drawable.ic_expense, R.drawable.ic_income,
            R.drawable.ic_people, R.drawable.ic_history, R.drawable.ic_chart, R.drawable.ic_bell,
            R.drawable.ic_camera, R.drawable.ic_cloud, R.drawable.ic_settings,
            R.drawable.ic_people, R.drawable.ic_calendar, R.drawable.ic_doc, R.drawable.ic_wallet,
            R.drawable.ic_lock, R.drawable.ic_home, R.drawable.ic_cloud, R.drawable.ic_chart
    };

    private static final int[] ACTION_LABELS = {
            R.string.nav_farms, R.string.nav_crops, R.string.nav_expenses, R.string.nav_income,
            R.string.nav_labour, R.string.nav_history, R.string.nav_report, R.string.nav_reminders,
            R.string.nav_photos, R.string.nav_backup, R.string.nav_settings,
            R.string.nav_ledger, R.string.nav_calendar, R.string.nav_stock, R.string.nav_loans,
            R.string.nav_insurance, R.string.nav_lease, R.string.nav_online, R.string.nav_charts
    };

    private TextView tvNet, tvNetStatus, tvIncome, tvExpense, tvNoReminders, tvNoActivity;
    private MaterialCardView cardOnboard;
    private LinearLayout remindersContainer, recentContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.menu_main);
        Drawable gear = toolbar.getMenu().findItem(R.id.action_settings).getIcon();
        if (gear != null) {
            gear = gear.mutate();
            gear.setTint(themeColor(com.google.android.material.R.attr.colorOnSurface));
            toolbar.getMenu().findItem(R.id.action_settings).setIcon(gear);
        }
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            return false;
        });

        cardOnboard = findViewById(R.id.cardOnboard);
        tvNet = findViewById(R.id.tvNet);
        tvNetStatus = findViewById(R.id.tvNetStatus);
        tvIncome = findViewById(R.id.tvIncome);
        tvExpense = findViewById(R.id.tvExpense);
        tvNoReminders = findViewById(R.id.tvNoReminders);
        tvNoActivity = findViewById(R.id.tvNoActivity);
        remindersContainer = findViewById(R.id.remindersContainer);
        recentContainer = findViewById(R.id.recentContainer);

        findViewById(R.id.btnOnboardAddFarm).setOnClickListener(v ->
                startActivity(new Intent(this, AddFarmActivity.class)));
        findViewById(R.id.btnAllReminders).setOnClickListener(v ->
                startActivity(new Intent(this, RemindersActivity.class)));
        findViewById(R.id.btnAllHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        buildQuickActions();
    }

    private void buildQuickActions() {
        GridLayout grid = findViewById(R.id.gridActions);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < ACTION_ICONS.length; i++) {
            View cell = inflater.inflate(R.layout.item_quick_action, grid, false);
            ImageView icon = cell.findViewById(R.id.ivQuickIcon);
            TextView label = cell.findViewById(R.id.tvQuickLabel);
            icon.setImageResource(ACTION_ICONS[i]);
            label.setText(ACTION_LABELS[i]);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(i % 4, 1f);
            lp.rowSpec = GridLayout.spec(i / 4);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            cell.setLayoutParams(lp);

            final int index = i;
            cell.setOnClickListener(v -> openAction(index));
            grid.addView(cell);
        }
    }

    private void openAction(int index) {
        switch (index) {
            case 0:
                startActivity(new Intent(this, FarmListActivity.class));
                break;
            case 1:
                startActivity(new Intent(this, CropListActivity.class));
                break;
            case 2: {
                Intent i = new Intent(this, TransactionListActivity.class);
                i.putExtra(TransactionListActivity.EXTRA_MODE, TransactionListActivity.MODE_EXPENSE);
                startActivity(i);
                break;
            }
            case 3: {
                Intent i = new Intent(this, TransactionListActivity.class);
                i.putExtra(TransactionListActivity.EXTRA_MODE, TransactionListActivity.MODE_INCOME);
                startActivity(i);
                break;
            }
            case 4:
                startActivity(new Intent(this, LabourActivity.class));
                break;
            case 5:
                startActivity(new Intent(this, HistoryActivity.class));
                break;
            case 6:
                startActivity(new Intent(this, ReportActivity.class));
                break;
            case 7:
                startActivity(new Intent(this, RemindersActivity.class));
                break;
            case 8:
                startActivity(new Intent(this, PhotoNotesActivity.class));
                break;
            case 9:
                startActivity(new Intent(this, BackupRestoreActivity.class));
                break;
            case 10:
                startActivity(new Intent(this, SettingsActivity.class));
                break;
            case 11:
                startActivity(new Intent(this, PartyListActivity.class));
                break;
            case 12:
                startActivity(new Intent(this, CalendarActivity.class));
                break;
            case 13:
                startActivity(new Intent(this, StockListActivity.class));
                break;
            case 14:
                startActivity(new Intent(this, LoanListActivity.class));
                break;
            case 15:
                startActivity(new Intent(this, InsuranceActivity.class));
                break;
            case 16:
                startActivity(new Intent(this, LeaseListActivity.class));
                break;
            case 17:
                startActivity(new Intent(this, OnlineActivity.class));
                break;
            case 18:
            default:
                startActivity(new Intent(this, ChartsActivity.class));
                break;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        Bg.io(() -> {
            com.khetardiary.app.util.AutoBackup.runIfDue(getApplicationContext());
            ReportData rd = ReportData.load(dao, null);
            List<ReminderItem> upcoming = dao.getUpcomingReminders(System.currentTimeMillis(), 3);
            boolean noFarms = dao.getAllFarms().isEmpty();
            List<HistoryRow> all = HistoryBuilder.load(this, dao);
            List<HistoryRow> recent = new ArrayList<>(all.subList(0, Math.min(4, all.size())));
            Bg.ui(() -> {
                if (isFinishing() || isDestroyed()) return;
                bind(rd, upcoming, noFarms, recent);
            });
        });
    }

    private void bind(ReportData rd, List<ReminderItem> upcoming, boolean noFarms, List<HistoryRow> recent) {
        int pos = ContextCompat.getColor(this, R.color.amountIncome);
        int neg = ContextCompat.getColor(this, R.color.amountExpense);

        tvNet.setText(Fmt.signedMoney(rd.net));
        tvNet.setTextColor(rd.net >= 0 ? pos : neg);
        tvNetStatus.setText(rd.net >= 0 ? R.string.dash_profit : R.string.dash_loss);
        tvNetStatus.setTextColor(rd.net >= 0 ? pos : neg);
        tvIncome.setText(Fmt.money(rd.income));
        tvExpense.setText(Fmt.money(rd.totalExpense));
        cardOnboard.setVisibility(noFarms ? View.VISIBLE : View.GONE);

        // Upcoming reminders
        remindersContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        if (upcoming.isEmpty()) {
            tvNoReminders.setVisibility(View.VISIBLE);
        } else {
            tvNoReminders.setVisibility(View.GONE);
            for (ReminderItem it : upcoming) {
                View row = inflater.inflate(R.layout.item_reminder, remindersContainer, false);
                TextView title = row.findViewById(R.id.tvTitle);
                TextView meta = row.findViewById(R.id.tvMeta);
                title.setText(it.reminder.title);
                String m = Fmt.dateTime(it.reminder.dateTime);
                if (!Fmt.isBlank(it.cropName)) {
                    m += " · " + getString(R.string.reminder_crop_prefix, it.cropName);
                }
                meta.setText(m);
                row.findViewById(R.id.btnDelete).setVisibility(View.GONE);
                row.findViewById(R.id.tvPastBadge).setVisibility(View.GONE);
                row.setOnClickListener(v -> startActivity(new Intent(this, RemindersActivity.class)));
                remindersContainer.addView(row);
            }
        }

        // Recent activity
        recentContainer.removeAllViews();
        if (recent.isEmpty()) {
            tvNoActivity.setVisibility(View.VISIBLE);
        } else {
            tvNoActivity.setVisibility(View.GONE);
            for (HistoryRow r : recent) {
                View row = inflater.inflate(R.layout.item_history, recentContainer, false);
                HistoryBuilder.bind(row, r, null);
                row.setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
                recentContainer.addView(row);
            }
        }
    }
}
