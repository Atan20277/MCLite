package com.atan.mclite.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.atan.mclite.R
import com.atan.mclite.core.model.InstanceConfig

class InstanceAdapter(
    private val onSelect: (InstanceConfig) -> Unit
) : RecyclerView.Adapter<InstanceAdapter.VH>() {

    private val items = mutableListOf<InstanceConfig>()
    private var selectedName: String? = null
    private var accentColor: Int = 0xFF7CFC8A.toInt()

    fun submit(list: List<InstanceConfig>, selected: String?, accent: Int) {
        items.clear()
        items.addAll(list)
        selectedName = selected
        accentColor = accent
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_instance, parent, false)
        return VH(view, onSelect)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position], items[position].name == selectedName, accentColor)
    }

    override fun getItemCount(): Int = items.size

    class VH(itemView: View, private val onSelect: (InstanceConfig) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val name: TextView = itemView.findViewById(R.id.instanceName)
        private val meta: TextView = itemView.findViewById(R.id.instanceMeta)
        private var bound: InstanceConfig? = null

        init {
            itemView.setOnClickListener { bound?.let(onSelect) }
        }

        fun bind(item: InstanceConfig, selected: Boolean, accent: Int) {
            bound = item
            name.text = item.name
            name.setTextColor(if (selected) accent else 0xFFD6D6D6.toInt())
            meta.text = "MC ${item.minecraftVersion} • loader ${item.modLoader} • ${item.status} • src: local instance repository${if (selected) " • SELECTED" else ""}"
        }
    }
}
