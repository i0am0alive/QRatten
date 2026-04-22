package com.example.qrattain;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class StudentJoinedClassAdapter extends RecyclerView.Adapter<StudentJoinedClassAdapter.ViewHolder> {

    private final Context context;
    private final List<JoinedClassModel> classList;
    private final OnClassClickListener listener;

    public interface OnClassClickListener {
        void onClassClick(JoinedClassModel model);
    }

    public StudentJoinedClassAdapter(Context context, List<JoinedClassModel> classList, OnClassClickListener listener) {
        this.context = context;
        this.classList = classList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_joined_class, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JoinedClassModel model = classList.get(position);
        holder.tvSubjectName.setText(model.subjectName.isEmpty() ? "Unnamed Subject" : model.subjectName);
        holder.tvClassCode.setText("Code: " + model.classCode);

        holder.cardView.setOnClickListener(v -> listener.onClassClick(model));
    }

    @Override
    public int getItemCount() {
        return classList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvSubjectName, tvClassCode;
        CardView cardView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSubjectName = itemView.findViewById(R.id.tvSubjectName);
            tvClassCode = itemView.findViewById(R.id.tvClassCode);
            cardView = itemView.findViewById(R.id.cardView);
        }
    }
}