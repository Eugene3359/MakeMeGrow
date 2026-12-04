package com.scipath.makemegrow.ui.dialog

import android.os.Bundle
import com.scipath.makemegrow.R
import com.scipath.makemegrow.data.model.Task

class TaskCompletionDialog : ConfirmationDialog() {

    override val titleId: Int = R.string.complete_task
    override val messageId: Int = R.string.complete_task_message
    override val confirmButtonTextId: Int = R.string.confirm

    override val requestKey: String = REQUEST_KEY
    override val resultKey: String = RESULT_KEY

    companion object {
        const val REQUEST_KEY = "complete_task_request"
        const val RESULT_KEY = "is_confirmed"
        const val ARG_TASK = "task"

        fun newInstance(task: Task) =
            TaskCompletionDialog().apply {
                arguments = Bundle().apply {
                    putSerializable(ARG_TASK, task)
                }
            }
    }

    override fun onConfirm() {
        setResult {
            putBoolean(resultKey, true)
            putSerializable(
                ARG_TASK,
                requireArguments().getSerializable(ARG_TASK) as Task
            )
        }
        dismiss()
    }
}