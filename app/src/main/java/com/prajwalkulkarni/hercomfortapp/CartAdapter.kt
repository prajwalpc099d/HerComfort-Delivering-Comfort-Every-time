package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.prajwalkulkarni.hercomfortapp.databinding.ItemCartBinding

class CartAdapter(
    private val cartItems: List<CartItem>,
    private val onCartAction: (CartItem, CartAction) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    inner class CartViewHolder(private val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(cartItem: CartItem) {
            binding.productName.text = cartItem.product.name
            binding.productDescription.text = cartItem.product.description
            binding.productPrice.text = "₹${String.format("%.2f", cartItem.product.price)}"
            binding.quantityText.text = cartItem.quantity.toString()
            binding.totalPrice.text = "₹${String.format("%.2f", cartItem.product.price * cartItem.quantity)}"
            
            // Load product image using Glide
            if (cartItem.product.imageUrl.isNotEmpty()) {
                Glide.with(binding.root.context)
                    .load(cartItem.product.imageUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(binding.productImage)
            } else {
                // Use placeholder if no image URL
                binding.productImage.setImageResource(android.R.drawable.ic_menu_gallery)
            }
            
            binding.increaseButton.setOnClickListener {
                onCartAction(cartItem, CartAction.INCREASE)
            }
            
            binding.decreaseButton.setOnClickListener {
                onCartAction(cartItem, CartAction.DECREASE)
            }
            
            binding.removeButton.setOnClickListener {
                onCartAction(cartItem, CartAction.REMOVE)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(cartItems[position])
    }

    override fun getItemCount(): Int = cartItems.size
} 