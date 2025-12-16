package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemSymptomHistoryBinding
import java.text.SimpleDateFormat
import java.util.*

class SymptomHistoryAdapter(private val symptoms: List<SymptomEntry>) : RecyclerView.Adapter<SymptomHistoryAdapter.SymptomViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SymptomViewHolder {
        val binding = ItemSymptomHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SymptomViewHolder(binding)
    }
    override fun onBindViewHolder(holder: SymptomViewHolder, position: Int) {
        holder.bind(symptoms[position])
    }
    override fun getItemCount() = symptoms.size
    class SymptomViewHolder(private val binding: ItemSymptomHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(entry: SymptomEntry) {
            binding.symptomIcon.text = "💊"
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            binding.dateText.text = sdf.format(entry.date)
            binding.symptomText.text = entry.symptoms.joinToString(", ")
        }
    }
} 