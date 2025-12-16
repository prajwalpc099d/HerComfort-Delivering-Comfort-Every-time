package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemMoodHistoryBinding
import java.text.SimpleDateFormat
import java.util.*

class MoodHistoryAdapter(private val moods: List<MoodEntry>) : RecyclerView.Adapter<MoodHistoryAdapter.MoodViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodViewHolder {
        val binding = ItemMoodHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MoodViewHolder(binding)
    }
    override fun onBindViewHolder(holder: MoodViewHolder, position: Int) {
        holder.bind(moods[position])
    }
    override fun getItemCount() = moods.size
    class MoodViewHolder(private val binding: ItemMoodHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(entry: MoodEntry) {
            val moodIcon = when {
                entry.mood.contains("Happy", true) -> "😊"
                entry.mood.contains("Neutral", true) -> "😐"
                entry.mood.contains("Sad", true) -> "😔"
                entry.mood.contains("Angry", true) -> "😠"
                entry.mood.contains("Anxious", true) -> "😰"
                entry.mood.contains("Tired", true) -> "😴"
                else -> "🙂"
            }
            binding.moodIcon.text = moodIcon
            binding.moodText.text = entry.mood
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            binding.dateText.text = sdf.format(entry.timestamp)
        }
    }
} 