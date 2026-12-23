package com.themarto.chessclock.select_theme

import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.themarto.chessclock.R
import com.themarto.chessclock.databinding.*
import com.themarto.chessclock.select_theme.models.*

sealed class ThemeItem(val layout: Int) {
    data class Preview(val theme: Theme) : ThemeItem(R.layout.theme_preview)
    data class Header(val title: Int) : ThemeItem(R.layout.theme_section_header)
    data class Row(val theme: Theme, val selected: Boolean) : ThemeItem(R.layout.theme_item)
}

private object ThemeDiff : DiffUtil.ItemCallback<ThemeItem>() {
    override fun areItemsTheSame(old: ThemeItem, new: ThemeItem) = when (old) {
        is ThemeItem.Row -> new is ThemeItem.Row && old.theme.key == new.theme.key
        is ThemeItem.Header -> old == new
        is ThemeItem.Preview -> new is ThemeItem.Preview
    }

    override fun areContentsTheSame(old: ThemeItem, new: ThemeItem) = old == new
}

class ThemeListAdapter(
    private val select: (ThemeKey) -> Unit,
    private val editTheme: (ThemeKey.Custom) -> Unit
) :
    ListAdapter<ThemeItem, ThemeListAdapter.Holder>(ThemeDiff) {

    class Holder(val binding: ViewBinding) : RecyclerView.ViewHolder(binding.root)

    fun show(state: ThemesState) = submitList(buildList {
        add(ThemeItem.Preview(state.active))
        if (state.custom.isNotEmpty()) {
            add(ThemeItem.Header(R.string.theme_customs))
            state.custom.forEach { add(ThemeItem.Row(it, it.key == state.selected)) }
        }
        add(ThemeItem.Header(R.string.theme_presets))
        state.presets.forEach { add(ThemeItem.Row(it, it.key == state.selected)) }
    })

    override fun getItemViewType(position: Int) = getItem(position).layout

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = LayoutInflater.from(parent.context)
        return Holder(when (viewType) {
            R.layout.theme_preview -> ThemePreviewBinding.inflate(inflater, parent, false)
            R.layout.theme_section_header -> ThemeSectionHeaderBinding.inflate(inflater, parent, false)
            else -> ThemeItemBinding.inflate(inflater, parent, false)
        })
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val binding = holder.binding
        val context = binding.root.context
        when (val item = getItem(position)) {
            is ThemeItem.Header -> (binding as ThemeSectionHeaderBinding).root.setText(item.title)
            is ThemeItem.Preview -> with(binding as ThemePreviewBinding) {
                render(item.theme.palette)
                activeName.text = item.theme.name(context)
                badge.setText(if (item.theme.key is ThemeKey.Custom) R.string.theme_custom else R.string.theme_preset)
                badge.background = GradientDrawable().apply {
                    cornerRadius = 100f
                    setColor(ContextCompat.getColor(context, R.color.grey_100))
                }
            }
            is ThemeItem.Row -> with(binding as ThemeItemBinding) {
                val palette = item.theme.palette
                name.text = item.theme.name(context)
                colors.text = context.getString(R.string.theme_pair,
                    ThemeUtils.hex(palette.top), ThemeUtils.hex(palette.bottom))
                swatch.background = SplitSwatch(palette)
                root.isSelected = item.selected
                root.setCardBackgroundColor(ContextCompat.getColor(context,
                    if (item.selected) R.color.grey_800 else R.color.grey_100))
                val text = ContextCompat.getColor(context,
                    if (item.selected) R.color.white else R.color.grey_900)
                name.setTextColor(text)
                colors.setTextColor(text)
                val custom = item.theme.key as? ThemeKey.Custom
                edit.isVisible = custom != null
                edit.setColorFilter(text)
                edit.contentDescription = context.getString(R.string.theme_edit_named, name.text)
                edit.setOnClickListener(null)
                if (custom != null) edit.setOnClickListener { editTheme(custom) }
                root.setOnClickListener { select(item.theme.key) }
            }
        }
    }
}

internal fun ThemePreviewBinding.render(palette: Palette) {
    top.setBackgroundColor(palette.top)
    bottom.setBackgroundColor(palette.bottom)
    topTime.setTextColor(palette.topText)
    topLabel.setTextColor(palette.topText)
    bottomTime.setTextColor(palette.bottomText)
    bottomLabel.setTextColor(palette.bottomText)
}

private class SplitSwatch(private val palette: Palette) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas: Canvas) {
        val oval = RectF(bounds)
        oval.inset(1f, 1f)
        paint.style = Paint.Style.FILL
        paint.color = palette.top
        canvas.drawArc(oval, 180f, 180f, true, paint)
        paint.color = palette.bottom
        canvas.drawArc(oval, 0f, 180f, true, paint)
        paint.style = Paint.Style.STROKE
        paint.color = 0x44000000
        canvas.drawOval(oval, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter }
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
