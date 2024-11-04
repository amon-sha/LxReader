/*
 * book reader based on crengine-ng
 * Copyright (C) 2024 by Aleksey Chernov <valexlin@gmail.com>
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

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import io.gitlab.coolreader_ng.project_s.db.DBServiceAccessor
import io.gitlab.coolreader_ng.project_s.recyclerview.utils.RecyclerViewSimpleItemOnClickListener
import java.io.File

class LibraryFragmentFolderView(
    dbServiceAccessor: DBServiceAccessor? = null,
    bookCoverManager: BookCoverManager? = null,
    settings: SRProperties? = null
) : LibraryFragmentBase(dbServiceAccessor, bookCoverManager, settings), AbleBackwards {

    private lateinit var mProgressView: View
    private lateinit var mProgressPopup: ProgressPopup
    private lateinit var mAdapter: LibraryFileListViewAdapter
    private lateinit var mRecyclerView: RecyclerView

    private var mPath = ""
    private val mFileList: ArrayList<FileInfo> = ArrayList()

    /**
     * Called when the fragment needs to update its view.
     */
    override fun onUpdateViewImpl() {
        if (mPath.isEmpty()) {
            if (StorageEnumerator.storageEntries.isNotEmpty())
                mPath = StorageEnumerator.storageEntries.first().path
        }
        showProgress()
        // Get folder contents in background thread
        BackgroundThread.postBackground {
            crEngineNGBinding?.let { cre ->
                val f = File(mPath)
                val list = cre.listFiles(f)
                val flist = ArrayList<FileInfo>()
                list?.let {
                    // TODO: filter unsupported files (if required)
                    for (item in it) {
                        if (null != item) {
                            flist.add(FileInfo(item))
                        }
                    }
                    // TODO: sort list
                } ?: run {
                    log.debug("list is null")
                }
                BackgroundThread.postGUI {
                    Utils.syncListByReference(mFileList, flist, mAdapter)
                    hideProgress()
                }
            } ?: run {
                log.error("crEngineNGBinding is null!")
            }
        }
    }

    /**
     * Called by the activity when the user presses Back.
     * @return true if this fragment processed and consumed the event;
     *  false - if this fragment ignores this event and it must be handled in the next element of the chain.
     */
    override fun onBackPressed(): Boolean {
        // TODO: implemented this
        return false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        mProgressView = inflater.inflate(R.layout.library_progress, container, false)
        return inflater.inflate(R.layout.library_fs, container, false)
    }

    override fun onViewCreated(contentView: View, savedInstanceState: Bundle?) {
        super.onViewCreated(contentView, savedInstanceState)

        mProgressPopup = ProgressPopup(contentView, mProgressView)

        val topAppBar = contentView.findViewById<MaterialToolbar>(R.id.topAppBar)
        mRecyclerView = contentView.findViewById(R.id.recyclerView)
        mAdapter = LibraryFileListViewAdapter(mFileList)
        mRecyclerView.layoutManager = LinearLayoutManager(context)
        mRecyclerView.adapter = mAdapter
        mRecyclerView.addItemDecoration(
            DividerItemDecoration(
                context,
                DividerItemDecoration.VERTICAL
            )
        )
        mRecyclerView.addOnItemTouchListener(
            RecyclerViewSimpleItemOnClickListener(
                requireContext(),
                true
            ).also {
                it.onItemSelectedListener =
                    object : RecyclerViewSimpleItemOnClickListener.OnItemSelectedListener() {
                        override fun onItemSelected(index: Int) {
                            val fileInfo =
                                if (index >= 0 && index < mFileList.size) mFileList[index] else null
                            fileInfo?.let { bi ->
                                if (bi.isDirectory) {
                                    mPath = mPath + File.separator + bi.fileName
                                    onUpdateViewImpl()
                                } else {
                                    // TODO: try to open book
                                }
                            }
                        }

                        override fun onLongPressed(index: Int) {
                            // TODO: think about this
                            // mRecyclerView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    }
            })

        ViewCompat.setOnApplyWindowInsetsListener(contentView) { _, windowInsets ->
            val mask = WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout()
            val insets = windowInsets.getInsets(mask)
            topAppBar.updatePadding(
                left = insets.left,
                right = insets.right,
                top = insets.top
            )
            val rvInsets = Insets.of(insets.left, 0, insets.right, insets.bottom)
            mRecyclerView.updatePadding(
                rvInsets.left,
                rvInsets.top,
                rvInsets.right,
                rvInsets.bottom
            )
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun showProgress() {
        mProgressPopup.isIndeterminate = true
        mProgressPopup.x = 0
        mProgressPopup.y = 0
        mProgressPopup.width = ViewGroup.LayoutParams.MATCH_PARENT
        mProgressPopup.height = ViewGroup.LayoutParams.MATCH_PARENT
        mProgressPopup.show()
    }

    private fun hideProgress() {
        mProgressPopup.hide()
    }

    companion object {
        private val log = SRLog.create("library.fs")
    }
}