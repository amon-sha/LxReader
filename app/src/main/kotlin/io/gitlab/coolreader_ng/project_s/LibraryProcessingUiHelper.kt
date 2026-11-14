/*
 * book reader based on crengine-ng
 * Copyright (C) 2024-2026 by Aleksey Chernov <valexlin@gmail.com>
 * Copyright (C) 2026 by Alejandro M. Medrano Gil <amedranogil@gmail.com>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.gitlab.coolreader_ng.project_s

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import io.gitlab.coolreader_ng.project_s.library.LibraryProcessingAccessor
import io.gitlab.coolreader_ng.project_s.library.LibraryProcessingBinder

/**
 * Common code for fragments that start operations of the library processing service
 * (copying books, importing fonts, indexing folders) and display their progress.
 *
 * Must be created in [Fragment.onCreate] of the owner fragment
 * since it registers an activity result callback.
 *
 * @param fragment owner fragment
 * @param progressContainerId id of the child container used to display the progress fragment
 */
internal class LibraryProcessingUiHelper(
    private val fragment: Fragment,
    private val progressContainerId: Int
) {
    private val mPostNotificationResultLauncher: ActivityResultLauncher<String> =
        fragment.registerForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
            log.info("post notification request permission result: $result")
        }
    private var mAccessor: LibraryProcessingAccessor? = null

    fun bind() {
        mAccessor = LibraryProcessingAccessor(fragment.requireContext())
        mAccessor?.bind()
    }

    fun unbind() {
        mAccessor?.unbind()
        mAccessor = null
    }

    fun runWithService(callback: LibraryProcessingAccessor.Callback) {
        mAccessor?.runWithService(callback)
    }

    /**
     * Starts the operation of the library processing service and shows its progress.
     * If the service is busy with another operation the user is notified and nothing is started.
     */
    fun startOperation(operation: (LibraryProcessingBinder) -> Unit) {
        ensurePostNotificationsAllowed()
        mAccessor?.runWithService(object : LibraryProcessingAccessor.Callback {
            override fun run(binder: LibraryProcessingBinder) {
                if (notifyIfBusy(binder))
                    return
                operation(binder)
                showProgress()
            }
        })
    }

    fun showProgress() {
        val transaction = fragment.childFragmentManager.beginTransaction()
        transaction.setReorderingAllowed(true)
        transaction.setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
        transaction.replace(progressContainerId, LibraryImportProgressFragment())
            .addToBackStack(null)
        transaction.commit()
    }

    /**
     * Handles the Back event for child fragments (progress view).
     * @return true if event consumed
     */
    fun onBackPressed(): Boolean {
        val childFragmentManager = fragment.childFragmentManager
        val child = childFragmentManager.findFragmentById(progressContainerId)
        if (child is AbleBackwards && child.onBackPressed())
            return true
        if (childFragmentManager.backStackEntryCount > 0) {
            childFragmentManager.popBackStack()
            return true
        }
        return false
    }

    /**
     * Checks whether the library processing service is already doing something else,
     * for example rescanning a linked folder, started when the library was opened.
     *
     * Only one operation at a time is possible, so instead of sending the user to a
     * progress screen that immediately reports "busy", tell them right away.
     *
     * @return true if the service is busy and the requested operation cannot be started
     */
    fun notifyIfBusy(binder: LibraryProcessingBinder): Boolean {
        if (!binder.isBusy())
            return false
        // TODO: Replace with Snackbar or Tooltip
        val toast = Toast.makeText(
            fragment.requireContext(),
            R.string.the_library_is_being_updated_try_again_later,
            Toast.LENGTH_LONG
        )
        toast.show()
        return true
    }

    fun ensurePostNotificationsAllowed() {
        if (!Utils.checkPostNotificationPermissions(fragment.requireContext())) {
            log.debug("No permission to post notifications")
            log.debug("requesting from user...")
            // TODO: Display an explanatory message to the user
            requestPostNotificationPermissions()
        }
    }

    private fun requestPostNotificationPermissions() {
        // Check or request permission to post notification
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // before API 33 (before Android 13)
            // already allowed after application installation
        } else {
            // API 33+ (Android 13+)
            val postNotificationsPermissionCheck =
                fragment.requireActivity()
                    .checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            if (PackageManager.PERMISSION_GRANTED != postNotificationsPermissionCheck) {
                log.info("Some permissions DENIED, requesting from user these permissions: ${Manifest.permission.POST_NOTIFICATIONS}")
                // request permission from user
                mPostNotificationResultLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                log.info("POST_NOTIFICATIONS permission already granted.")
            }
        }
    }

    companion object {
        private val log = SRLog.create("library.ui")
    }
}
