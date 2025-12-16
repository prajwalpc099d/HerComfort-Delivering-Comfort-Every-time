package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemCategoryBinding

class ArticleCategoryAdapter(
    private val categories: List<String>,
    private val onCategoryClick: (String) -> Unit
) : RecyclerView.Adapter<ArticleCategoryAdapter.CategoryViewHolder>() {

    private var selectedPosition = 0

    inner class CategoryViewHolder(private val binding: ItemCategoryBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(category: String, position: Int) {
            binding.categoryText.text = category
            
            // Set selected state with enhanced colors
            if (position == selectedPosition) {
                binding.categoryChip.setCardBackgroundColor(binding.root.context.getColor(R.color.primaryPink))
                binding.categoryText.setTextColor(binding.root.context.getColor(R.color.white))
            } else {
                binding.categoryChip.setCardBackgroundColor(binding.root.context.getColor(R.color.white))
                binding.categoryText.setTextColor(binding.root.context.getColor(R.color.black))
            }
            
            binding.categoryChip.setOnClickListener {
                val previousPosition = selectedPosition
                selectedPosition = position
                notifyItemChanged(previousPosition)
                notifyItemChanged(selectedPosition)
                onCategoryClick(category)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(categories[position], position)
    }

    override fun getItemCount(): Int = categories.size
} 