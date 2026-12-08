package me.proxer.app.ui.view

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.View.MeasureSpec.AT_MOST
import android.view.View.MeasureSpec.UNSPECIFIED
import android.view.View.MeasureSpec.makeMeasureSpec
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.withStyledAttributes
import com.jakewharton.rxbinding3.view.clicks
import com.uber.autodispose.android.ViewScopeProvider
import com.uber.autodispose.autoDisposable
import io.reactivex.subjects.PublishSubject
import me.proxer.app.R
import me.proxer.app.util.extension.resolveColor

/**
 * A simple wrap-content row layout with an optional maxLines limit and a "show all" button.
 * Replaces the former FlexboxLayout-based implementation (the flexbox artifact is no longer
 * available on public Maven repositories); only flexWrap="wrap" semantics are supported.
 *
 * @author Ruben Gees
 */
class MaxLineFlexboxLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ViewGroup(context, attrs, defStyleAttr) {

    val showAllEvents: PublishSubject<Unit> = PublishSubject.create()

    var maxLines = Int.MAX_VALUE

    private var currentWidth: Int = 0
    private var currentLine: Int = 1
    private var isShowAllButtonEnabled = false

    init {
        if (attrs != null) {
            context.withStyledAttributes(attrs, R.styleable.MaxLineFlexboxLayout) {
                maxLines = getInt(R.styleable.MaxLineFlexboxLayout_maxLines, Int.MAX_VALUE)
            }
        }
    }

    override fun removeAllViews() {
        isShowAllButtonEnabled = false
        currentWidth = 0
        currentLine = 1

        super.removeAllViews()
    }

    override fun addView(child: View) {
        if (canAddView(child)) {
            if (width != 0) {
                if (currentWidth + child.measuredWidth > width) {
                    currentWidth = child.measuredWidth
                    currentLine++
                } else {
                    currentWidth += child.measuredWidth
                }
            }

            super.addView(child)
        }
    }

    fun canAddView(view: View): Boolean {
        if (view.measuredWidth == 0) {
            // Before layout there is no width to measure against; use an unconstrained spec.
            val widthSpec = if (width != 0) makeMeasureSpec(width, AT_MOST) else makeMeasureSpec(0, UNSPECIFIED)
            view.measure(widthSpec, makeMeasureSpec(0, UNSPECIFIED))
        }

        if (width == 0) return true

        return currentWidth + view.measuredWidth <= width || currentLine + 1 <= maxLines
    }

    fun enableShowAllButton() {
        if (isShowAllButtonEnabled) return

        val container = FrameLayout(context)
        val button = AppCompatButton(context, null, android.R.attr.borderlessButtonStyle)

        button.text = context.getString(R.string.fragment_media_info_show_all)
        button.layoutParams = FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER)
        button.setTextColor(context.resolveColor(R.attr.colorSecondary))

        button.clicks()
            .doOnNext { maxLines = Int.MAX_VALUE }
            .autoDisposable(ViewScopeProvider.from(this))
            .subscribe(showAllEvents)

        container.layoutParams = LayoutParams(MATCH_PARENT, WRAP_CONTENT)

        container.addView(button)
        super.addView(container)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxWidth = MeasureSpec.getSize(widthMeasureSpec)
        var widthUsed = 0
        var lineHeight = 0
        var totalHeight = 0
        var widest = 0

        for (i in 0 until childCount) {
            val child = getChildAt(i)

            if (child.visibility == GONE) continue

            measureChild(child, widthMeasureSpec, heightMeasureSpec)

            if (widthUsed + child.measuredWidth > maxWidth && widthUsed > 0) {
                totalHeight += lineHeight
                widest = maxOf(widest, widthUsed)
                widthUsed = 0
                lineHeight = 0
            }

            widthUsed += child.measuredWidth
            lineHeight = maxOf(lineHeight, child.measuredHeight)
        }

        totalHeight += lineHeight
        widest = maxOf(widest, widthUsed)

        setMeasuredDimension(
            resolveSize(widest, widthMeasureSpec),
            resolveSize(totalHeight, heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxWidth = r - l
        var x = 0
        var y = 0
        var lineHeight = 0

        for (i in 0 until childCount) {
            val child = getChildAt(i)

            if (child.visibility == GONE) continue

            if (x + child.measuredWidth > maxWidth && x > 0) {
                x = 0
                y += lineHeight
                lineHeight = 0
            }

            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
            x += child.measuredWidth
            lineHeight = maxOf(lineHeight, child.measuredHeight)
        }
    }

    override fun generateDefaultLayoutParams() = LayoutParams(WRAP_CONTENT, WRAP_CONTENT)

    override fun checkLayoutParams(p: LayoutParams?) = p != null

    override fun generateLayoutParams(p: LayoutParams) = LayoutParams(p)
}
