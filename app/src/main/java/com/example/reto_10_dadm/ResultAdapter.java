package com.example.reto_10_dadm;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reto_10_dadm.databinding.ItemResultBinding;

public class ResultAdapter extends ListAdapter<MainActivity.UIItem, ResultAdapter.Holder> {

    private static final DiffUtil.ItemCallback<MainActivity.UIItem> DIFF = new DiffUtil.ItemCallback<MainActivity.UIItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull MainActivity.UIItem a, @NonNull MainActivity.UIItem b) {
            return a == b;
        }

        @Override
        public boolean areContentsTheSame(@NonNull MainActivity.UIItem a, @NonNull MainActivity.UIItem b) {
            return a.title.equals(b.title) && a.sub.equals(b.sub);
        }
    };
    private final OnClick onClick;

    public ResultAdapter(OnClick onClick) {
        super(DIFF);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemResultBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        h.bind(getItem(position));
    }

    public interface OnClick {
        void invoke(MainActivity.UIItem item);
    }

    class Holder extends RecyclerView.ViewHolder {
        private final ItemResultBinding b;

        Holder(ItemResultBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(MainActivity.UIItem it) {
            b.tvTitle.setText(it.title);
            b.tvSub.setText(it.sub);
            b.getRoot().setOnClickListener(v -> onClick.invoke(it));
        }
    }
}
