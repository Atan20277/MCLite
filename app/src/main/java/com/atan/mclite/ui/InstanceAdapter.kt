package com.atan.mclite.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.atan.mclite.R
import com.atan.mclite.core.model.InstanceEntry

class InstanceAdapter(
    private val onSelect: (InstanceEntry) -> Unit
) : RecyclerView.Adapter<InstanceAdapter.VH>() {

    private val items = mutableListOf<InstanceEntry>()
    private var selectedName: String? = null
    private var accentColor: Int = 0xFF7CFC8A.toInt()

    fun submit(list: List<InstanceEntry>, selected: String?, accent: Int) {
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

    class VH(itemView: View, private val onSelect: (InstanceEntry) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val name: TextView = itemView.findViewById(R.id.instanceName)
        private val meta: TextView = itemView.findViewById(R.id.instanceMeta)
        private var bound: InstanceEntry? = null

        init {
            itemView.setOnClickListener { bound?.let(onSelect) }
        }

        fun bind(item: InstanceEntry, selected: Boolean, accent: Int) {
            bound = item
            val suffix = if (item.isPreview) " [PREVIEW]" else ""
            name.text = item.name + suffix
            name.setTextColor(if (selected) accent else 0xFFD6D6D6.toInt())
            meta.text = "MC ${item.minecraftVersion} • source: ${item.source}${if (selected) " • SELECTED" else ""}"
        }
    }
}
