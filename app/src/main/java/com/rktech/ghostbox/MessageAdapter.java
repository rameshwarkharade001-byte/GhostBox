package com.rktech.ghostbox;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.VH> {

    private List<MessageItem> items;
    private final SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());

    public MessageAdapter(List<MessageItem> items) {
        this.items = items;
    }

    public void updateData(List<MessageItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MessageItem item = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvSender.setText(item.sender);
        holder.tvMessage.setText(item.message);
        holder.tvTime.setText(sdf.format(new Date(item.timestamp)));
        holder.tvAppTag.setText(item.appSource);

        if ("INSTAGRAM".equals(item.appSource)) {
            holder.tvAppTag.setTextColor(ContextCompat.getColor(ctx, R.color.insta_pink));
            holder.tvAppTag.setBackgroundResource(R.drawable.bg_badge_red);
        } else {
            holder.tvAppTag.setTextColor(ContextCompat.getColor(ctx, R.color.status_emerald));
            holder.tvAppTag.setBackgroundResource(R.drawable.bg_badge_emerald);
        }

        holder.itemView.setOnLongClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("GhostBox", item.message));
            Toast.makeText(ctx, "Message copied", Toast.LENGTH_SHORT).show();
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvSender, tvMessage, tvTime, tvAppTag;

        VH(@NonNull View itemView) {
            super(itemView);
            tvSender = itemView.findViewById(R.id.tvSender);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvAppTag = itemView.findViewById(R.id.tvAppTag);
        }
    }
}
