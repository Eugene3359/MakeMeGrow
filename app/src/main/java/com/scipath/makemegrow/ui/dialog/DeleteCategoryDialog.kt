package com.scipath.makemegrow.ui.dialog

import android.os.Bundle
import com.scipath.makemegrow.R
import com.scipath.makemegrow.data.model.Category

class DeleteCategoryDialog : ConfirmationDialog() {

    override val titleId: Int = R.string.delete_category
    override val messageId: Int = R.string.delete_category_message
    override val confirmButtonTextId: Int = R.string.delete

    override val requestKey: String = REQUEST_KEY
    override val resultKey: String = RESULT_KEY

    companion object {
        const val REQUEST_KEY = "delete_category_request"
        const val RESULT_KEY = "is_confirmed"
        const val ARG_CATEGORY = "category"

        fun newInstance(category: Category) =
            DeleteCategoryDialog().apply {
                arguments = Bundle().apply {
                    putSerializable(ARG_CATEGORY, category)
                }
            }
    }

    override fun onConfirm() {
        setResult {
            putBoolean(resultKey, true)
            putSerializable(
                ARG_CATEGORY,
                requireArguments().getSerializable(ARG_CATEGORY) as Category
            )
        }
        dismiss()
    }
}