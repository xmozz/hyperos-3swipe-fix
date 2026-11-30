package com.xmozz.hyperosfixes

import android.content.Context
import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

/** A real, searchable app picker showing every launchable app with its icon. */
object AppPicker {

    private data class Entry(val label: String, val pkg: String)

    @Suppress("DEPRECATION")
    fun show(context: Context, onPick: (String) -> Unit) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            pm.queryIntentActivities(launcherIntent, 0)
        } catch (_: Exception) {
            emptyList()
        }
        val all = resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = try {
                    info.loadLabel(pm)?.toString() ?: pkg
                } catch (_: Exception) {
                    pkg
                }
                Entry(label, pkg)
            }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_app_picker, null)
        val search = view.findViewById<EditText>(R.id.appSearch)
        val list = view.findViewById<ListView>(R.id.appList)

        val adapter = object : BaseAdapter() {
            var items: List<Entry> = all
                set(value) {
                    field = value
                    notifyDataSetChanged()
                }

            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val v = convertView
                    ?: LayoutInflater.from(context).inflate(R.layout.item_app, parent, false)
                val e = items[position]
                val icon = try { pm.getApplicationIcon(e.pkg) } catch (_: Exception) { null }
                v.findViewById<ImageView>(R.id.appIcon).setImageDrawable(icon)
                v.findViewById<TextView>(R.id.appLabel).text = e.label
                v.findViewById<TextView>(R.id.appPackage).text = e.pkg
                return v
            }
        }
        list.adapter = adapter

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                adapter.items = if (q.isEmpty()) all
                else all.filter { it.label.lowercase().contains(q) || it.pkg.lowercase().contains(q) }
            }
        })

        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.ai_pick_app)
            .setView(view)
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.window?.setLayout(
                (context.resources.displayMetrics.widthPixels * 0.92).toInt(),
                (context.resources.displayMetrics.heightPixels * 0.72).toInt()
            )
        }
        list.setOnItemClickListener { _, _, position, _ ->
            onPick(adapter.items[position].pkg)
            dialog.dismiss()
        }
        dialog.show()
    }
}
