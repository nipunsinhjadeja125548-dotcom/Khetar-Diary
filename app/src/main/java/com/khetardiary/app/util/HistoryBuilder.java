package com.khetardiary.app.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.khetardiary.app.R;
import com.khetardiary.app.data.AdvanceItem;
import com.khetardiary.app.data.AttendanceItem;
import com.khetardiary.app.data.ExpenseItem;
import com.khetardiary.app.data.IncomeItem;
import com.khetardiary.app.data.KhetarDao;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Builds the unified activity feed (expenses, sales, attendance, advances) and binds its rows. */
public final class HistoryBuilder {

    private HistoryBuilder() {
    }

    public static List<HistoryRow> load(Context ctx, KhetarDao dao) {
        List<HistoryRow> rows = new ArrayList<>();

        for (ExpenseItem it : dao.getAllExpenseItems()) {
            HistoryRow r = new HistoryRow();
            r.kind = HistoryRow.KIND_EXPENSE;
            r.refId = it.expense.id;
            r.cropId = it.expense.cropId;
            r.date = it.expense.date;
            r.amount = it.expense.amount;
            r.positive = false;
            r.paymentStatus = Fmt.normalizePaymentStatus(it.expense.paymentStatus);
            String type = Fmt.expenseType(ctx, it.expense.type);
            String note = it.expense.note == null ? "" : it.expense.note.trim();
            r.title = note.isEmpty() ? type : type + " · " + note;
            r.subtitle = it.cropName + " · " + Fmt.date(it.expense.date);
            rows.add(r);
        }

        for (IncomeItem it : dao.getAllIncomeItems()) {
            HistoryRow r = new HistoryRow();
            r.kind = HistoryRow.KIND_INCOME;
            r.refId = it.income.id;
            r.cropId = it.income.cropId;
            r.date = it.income.date;
            r.amount = it.income.amount;
            r.positive = true;
            r.paymentStatus = Fmt.normalizePaymentStatus(it.income.paymentStatus);
            String note = it.income.note == null ? "" : it.income.note.trim();
            r.title = note.isEmpty() ? ctx.getString(R.string.income_default_title) : note;
            String sub = it.cropName + " · " + Fmt.date(it.income.date);
            if (it.income.quantity > 0 && it.income.rate > 0) {
                sub += " · " + ctx.getString(R.string.income_meta,
                        Fmt.num(it.income.quantity), Fmt.money(it.income.rate));
            }
            r.subtitle = sub;
            rows.add(r);
        }

        for (AttendanceItem it : dao.getAllAttendanceItems()) {
            HistoryRow r = new HistoryRow();
            r.kind = HistoryRow.KIND_ATTENDANCE;
            r.refId = it.attendance.id;
            r.workerId = it.attendance.workerId;
            r.cropId = it.attendance.cropId;
            r.date = it.attendance.date;
            r.amount = it.attendance.wage;
            r.positive = false;
            r.title = ctx.getString(R.string.history_attendance_title, it.workerName);
            r.subtitle = it.cropName + " · " + Fmt.date(it.attendance.date);
            rows.add(r);
        }

        for (AdvanceItem it : dao.getAllAdvanceItems()) {
            HistoryRow r = new HistoryRow();
            r.kind = HistoryRow.KIND_ADVANCE;
            r.refId = it.advance.id;
            r.workerId = it.advance.workerId;
            r.cropId = 0;
            r.date = it.advance.date;
            r.amount = it.advance.amount;
            r.positive = false;
            String note = it.advance.note == null ? "" : it.advance.note.trim();
            String title = ctx.getString(R.string.history_advance_title, it.workerName);
            r.title = note.isEmpty() ? title : title + " · " + note;
            r.subtitle = Fmt.date(it.advance.date);
            rows.add(r);
        }

        Collections.sort(rows, (a, b) -> {
            int c = Long.compare(b.date, a.date);
            if (c != 0) return c;
            return Integer.compare(b.kind, a.kind);
        });
        return rows;
    }

    public static int iconForKind(int kind) {
        switch (kind) {
            case HistoryRow.KIND_INCOME:
                return R.drawable.ic_income;
            case HistoryRow.KIND_ATTENDANCE:
                return R.drawable.ic_people;
            case HistoryRow.KIND_ADVANCE:
                return R.drawable.ic_wallet;
            case HistoryRow.KIND_EXPENSE:
            default:
                return R.drawable.ic_expense;
        }
    }

    /**
     * Fills one item_history row.
     *
     * @param onDelete when null the delete button is hidden
     */
    public static void bind(View v, HistoryRow row, View.OnClickListener onDelete) {
        Context c = v.getContext();
        ImageView ivIcon = v.findViewById(R.id.ivIcon);
        TextView tvTitle = v.findViewById(R.id.tvTitle);
        TextView tvSubtitle = v.findViewById(R.id.tvSubtitle);
        TextView tvAmount = v.findViewById(R.id.tvAmount);
        TextView tvStatus = v.findViewById(R.id.tvStatus);
        View btnDelete = v.findViewById(R.id.btnDelete);

        int color = ContextCompat.getColor(c, row.positive ? R.color.amountIncome : R.color.amountExpense);
        ivIcon.setImageResource(iconForKind(row.kind));
        ivIcon.setImageTintList(ColorStateList.valueOf(color));
        tvTitle.setText(row.title);
        tvSubtitle.setText(row.subtitle);
        tvAmount.setTextColor(color);
        tvAmount.setText((row.positive ? "+" : "-") + Fmt.money(row.amount));

        if (tvStatus != null) {
            if (Fmt.isBlank(row.paymentStatus)) {
                tvStatus.setVisibility(View.GONE);
            } else {
                boolean unpaid = Fmt.isUnpaid(row.paymentStatus);
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(unpaid ? R.string.status_unpaid : R.string.status_paid);
                tvStatus.setTextColor(ContextCompat.getColor(c,
                        unpaid ? R.color.statusUnpaid : R.color.statusPaid));
            }
        }

        if (onDelete == null) {
            btnDelete.setVisibility(View.GONE);
        } else {
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(onDelete);
        }
    }
}
