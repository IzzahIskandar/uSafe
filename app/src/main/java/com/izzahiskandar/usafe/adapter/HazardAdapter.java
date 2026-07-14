package com.izzahiskandar.usafe.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.izzahiskandar.usafe.R;
import com.izzahiskandar.usafe.models.Hazard;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HazardAdapter extends RecyclerView.Adapter<HazardAdapter.ViewHolder> {

    public interface OnReportActionListener {
        void onEdit(Hazard hazard);
        void onDelete(Hazard hazard);
    }

    private final List<Hazard> list;
    private final OnReportActionListener listener;

    public HazardAdapter(List<Hazard> list,
                         OnReportActionListener listener) {

        this.list = list;
        this.listener = listener;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView txtCategory;
        TextView txtDescription;
        TextView txtTime;

        ImageView imgHazard;
        ImageButton btnMore;

        ViewHolder(@NonNull View itemView) {
            super(itemView);

            imgHazard = itemView.findViewById(R.id.imgHazard);
            txtCategory = itemView.findViewById(R.id.txtCategory);
            txtDescription = itemView.findViewById(R.id.txtDescription);
            txtTime = itemView.findViewById(R.id.txtTime);
            btnMore = itemView.findViewById(R.id.btnMore);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_report, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position) {

        Hazard hazard = list.get(position);

        String category;

        switch (hazard.getCategory()) {

            case "Fire":
                category = "🔥 Fire";
                break;

            case "Flood":
                category = "🌊 Flood";
                break;

            case "Road Hazard":
                category = "🚧 Road Hazard";
                break;

            case "Fallen Tree":
                category = "🌳 Fallen Tree";
                break;

            case "Landslide":
                category = "⛰️ Landslide";
                break;

            default:
                category = "⚠️ Other";
                break;
        }

        holder.txtCategory.setText(category);
        holder.txtDescription.setText(hazard.getDescription());

        String date = new SimpleDateFormat(
                "dd MMM yyyy",
                Locale.getDefault())
                .format(new Date(hazard.getTimestamp()));

        holder.txtTime.setText(date);

        Glide.with(holder.itemView.getContext())
                .load(hazard.getImageUrl())
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .into(holder.imgHazard);

        // Popup Menu
        holder.btnMore.setOnClickListener(v -> {

            PopupMenu popupMenu = new PopupMenu(
                    holder.itemView.getContext(),
                    holder.btnMore);

            popupMenu.getMenuInflater().inflate(
                    R.menu.report_options_menu,
                    popupMenu.getMenu());

            popupMenu.setOnMenuItemClickListener(item -> {

                if (item.getItemId() == R.id.action_edit) {

                    listener.onEdit(hazard);
                    return true;

                } else if (item.getItemId() == R.id.action_delete) {

                    listener.onDelete(hazard);
                    return true;
                }

                return false;
            });

            popupMenu.show();

        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}