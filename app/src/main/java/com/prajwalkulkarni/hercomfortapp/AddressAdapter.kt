package com.prajwalkulkarni.hercomfortapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.prajwalkulkarni.hercomfortapp.databinding.ItemAddressBinding

class AddressAdapter(
    private val addresses: List<Address>,
    private val onAddressClick: (Address) -> Unit,
    private val onEditClick: (Address) -> Unit,
    private val onDeleteClick: (Address) -> Unit,
    private val onSetDefaultClick: (Address) -> Unit
) : RecyclerView.Adapter<AddressAdapter.AddressViewHolder>() {

    inner class AddressViewHolder(private val binding: ItemAddressBinding) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(address: Address) {
            binding.addressName.text = address.name
            binding.addressPhone.text = address.phone
            binding.addressText.text = address.getFullAddress()
            
            // Set default badge visibility
            if (address.isDefault) {
                binding.defaultBadge.visibility = View.VISIBLE
                binding.setDefaultButton.visibility = View.GONE
            } else {
                binding.defaultBadge.visibility = View.GONE
                binding.setDefaultButton.visibility = View.VISIBLE
            }
            
            // Ensure edit and delete buttons are always visible
            binding.editAddressButton.visibility = View.VISIBLE
            binding.deleteAddressButton.visibility = View.VISIBLE
            
            binding.addressCard.setOnClickListener {
                onAddressClick(address)
            }
            
            binding.editAddressButton.setOnClickListener {
                onEditClick(address)
            }
            
            binding.deleteAddressButton.setOnClickListener {
                onDeleteClick(address)
            }
            
            binding.setDefaultButton.setOnClickListener {
                onSetDefaultClick(address)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AddressViewHolder {
        val binding = ItemAddressBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AddressViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AddressViewHolder, position: Int) {
        holder.bind(addresses[position])
    }

    override fun getItemCount(): Int = addresses.size
} 