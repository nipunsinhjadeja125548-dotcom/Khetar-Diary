package com.khetardiary.app.util;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal RecyclerView adapter: the caller supplies a binder that fills one item layout.
 */
public class SimpleAdapter<T> extends RecyclerView.Adapter<SimpleAdapter.Holder> {

    public interface Binder<T> {
        void onBind(View itemView, T item, int position);
    }

    private final int itemLayout;
    private final Binder<T> binder;
    private final List<T> items = new ArrayList<>();

    public SimpleAdapter(int itemLayout, Binder<T> binder) {
        this.itemLayout = itemLayout;
        this.binder = binder;
    }

    public void submit(List<T> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    public List<T> getItems() {
        return items;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(itemLayout, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        binder.onBind(holder.itemView, items.get(position), position);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        public Holder(@NonNull View itemView) {
            super(itemView);
        }
    }
}
