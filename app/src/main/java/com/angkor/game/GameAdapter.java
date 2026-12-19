package com.angkor.game;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying the 2-column neon red Game Library grid.
 */
public class GameAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder> {

    public interface OnGameActionListener {
        void onPlay(GameManager.GameItem item);
        void onToggleFavorite(GameManager.GameItem item, int position);
        void onLongPress(GameManager.GameItem item);
    }

    private final List<GameManager.GameItem> items = new ArrayList<>();
    private final OnGameActionListener listener;

    public GameAdapter(OnGameActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<GameManager.GameItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GameViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_game_card, parent, false);
        return new GameViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GameViewHolder holder, int position) {
        final GameManager.GameItem item = items.get(position);
        holder.ivIcon.setImageDrawable(item.icon);
        holder.tvName.setText(item.name);
        holder.tvPackage.setText(item.packageName);

        if (item.isFavorite) {
            holder.btnFav.setImageResource(R.drawable.ic_star_filled);
            holder.btnFav.setColorFilter(0xFFFF2020);
        } else {
            holder.btnFav.setImageResource(R.drawable.ic_star_outline);
            holder.btnFav.setColorFilter(0xFFB0B0B0);
        }

        if (item.recentRank >= 0) {
            holder.tvBadge.setText("RECENT");
            holder.tvBadge.setTextColor(0xFF22E584);
        } else if (item.isDetectedGame) {
            holder.tvBadge.setText("GAME");
            holder.tvBadge.setTextColor(0xFFFF2020);
        } else {
            holder.tvBadge.setText("ADDED");
            holder.tvBadge.setTextColor(0xFF38BDF8);
        }

        holder.btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onPlay(item);
            }
        });
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onPlay(item);
            }
        });
        holder.btnFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onToggleFavorite(item, pos);
                }
            }
        });
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                listener.onLongPress(item);
                return true;
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class GameViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final ImageButton btnFav;
        final TextView tvName;
        final TextView tvPackage;
        final TextView tvBadge;
        final View btnPlay;

        GameViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_game_icon);
            btnFav = itemView.findViewById(R.id.btn_game_fav);
            tvName = itemView.findViewById(R.id.tv_game_name);
            tvPackage = itemView.findViewById(R.id.tv_game_package);
            tvBadge = itemView.findViewById(R.id.tv_game_badge);
            btnPlay = itemView.findViewById(R.id.btn_game_play);
        }
    }
}
