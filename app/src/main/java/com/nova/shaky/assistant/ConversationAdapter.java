package com.nova.shaky.assistant;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nova.shaky.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ViewHolder> {

    private final List<ConversationItem> items = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());

    public void addMessage(ConversationItem item) {
        items.add(item);
        notifyItemInserted(items.size() - 1);
    }

    public void setMessages(List<ConversationItem> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation_bubble, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ConversationItem item = items.get(position);
        String formattedTime = timeFormat.format(new Date(item.getTimestamp()));

        if (item.getSender() == ConversationItem.Sender.USER) {
            holder.layoutUser.setVisibility(View.VISIBLE);
            holder.layoutAssistant.setVisibility(View.GONE);
            holder.tvUserMessage.setText(item.getText());
            holder.tvUserTime.setText(formattedTime);
        } else {
            holder.layoutUser.setVisibility(View.GONE);
            holder.layoutAssistant.setVisibility(View.VISIBLE);
            holder.tvAssistantMessage.setText(item.getText());
            holder.tvAssistantTime.setText(formattedTime);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutUser;
        LinearLayout layoutAssistant;
        TextView tvUserMessage;
        TextView tvUserTime;
        TextView tvAssistantMessage;
        TextView tvAssistantTime;

        ViewHolder(View itemView) {
            super(itemView);
            layoutUser = itemView.findViewById(R.id.layout_user);
            layoutAssistant = itemView.findViewById(R.id.layout_assistant);
            tvUserMessage = itemView.findViewById(R.id.tv_user_message);
            tvUserTime = itemView.findViewById(R.id.tv_user_time);
            tvAssistantMessage = itemView.findViewById(R.id.tv_assistant_message);
            tvAssistantTime = itemView.findViewById(R.id.tv_assistant_time);
        }
    }
}
