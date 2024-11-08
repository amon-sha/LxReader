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

import android.content.Intent
import android.graphics.Point
import android.net.Uri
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
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import io.gitlab.coolreader_ng.project_s.db.DBServiceAccessor
import io.gitlab.coolreader_ng.project_s.recyclerview.utils.RecyclerViewSimpleItemOnClickListener
import java.io.File
import java.util.Stack

class LibraryFragmentFolderView(
    dbServiceAccessor: DBServiceAccessor? = null,
    bookCoverManager: BookCoverManager? = null,
    settings: SRProperties? = null
) : LibraryFragmentBase(dbServiceAccessor, bookCoverManager, settings), AbleBackwards {

    enum class FileSortType {
        SortNone,
        SortByName,
        SortByExt,
        SortBySize,
        SortByDate
    }

    data class FileSorting(
        var sortType: FileSortType = FileSortType.SortNone,
        var sortDesc: Boolean = false
    )

    private lateinit var mProgressView: View
    private lateinit var mProgressPopup: ProgressPopup
    private lateinit var mAdapter: LibraryFileListViewAdapter
    private lateinit var mRecyclerView: RecyclerView
    private lateinit var mAppBarLayout: AppBarLayout
    private lateinit var mTopAppBar: MaterialToolbar
    private lateinit var mFabScrollToTop: FloatingActionButton
    private var mRecyclerViewScrollPoxX = 0
    private var mRecyclerViewScrollPoxY = 0
    private val mRecyclerViewPosStack = Stack<Point>()

    private var mPath = ""
    private val mFileList: ArrayList<FileInfo> = ArrayList()
    private val fileSorting = FileSorting(FileSortType.SortByName, sortDesc = false)

    /**
     * Called when the fragment needs to update its view.
     */
    override fun onUpdateViewImpl() {
        if (mPath.isEmpty()) {
            if (StorageEnumerator.storageEntries.isNotEmpty())
                mPath = StorageEnumerator.storageEntries.first().path
        }
        updateFileList(false)
    }

    override fun onHideFragment() {
    }

    /**
     * Called by the activity when the user presses Back.
     * @return true if this fragment processed and consumed the event;
     *  false - if this fragment ignores this event and it must be handled in the next element (parent) of the chain.
     */
    override fun onBackPressed(): Boolean {
        return backToParentImpl()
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

        mAppBarLayout = contentView.findViewById(R.id.appBarLayout)
        mTopAppBar = contentView.findViewById(R.id.topAppBar)
        mRecyclerView = contentView.findViewById(R.id.recyclerView)
        mFabScrollToTop = contentView.findViewById<FloatingActionButton>(R.id.fabScrollToTop)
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
                                    // Save current scroll position to stack
                                    val scrollPos =
                                        Point(mRecyclerViewScrollPoxX, mRecyclerViewScrollPoxY)
                                    mRecyclerViewPosStack.push(scrollPos)
                                    // Change current path
                                    mPath = mPath + File.separator + bi.fileName
                                    updateFileList(false)
                                    mRecyclerViewScrollPoxX = 0
                                    mRecyclerViewScrollPoxY = 0
                                } else {
                                    // try to open book
                                    openBookInReaderViewImpl(bi)
                                }
                            }
                        }

                        override fun onLongPressed(index: Int) {
                        }
                    }
            })
        mRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                mRecyclerViewScrollPoxX += dx
                mRecyclerViewScrollPoxY += dy
                if (mRecyclerViewScrollPoxY > mRecyclerView.height / 3) {
                    if (mFabScrollToTop.isOrWillBeHidden)
                        mFabScrollToTop.show()
                } else {
                    if (mFabScrollToTop.isOrWillBeShown)
                        mFabScrollToTop.hide()
                }
                super.onScrolled(recyclerView, dx, dy)
            }
        })
        mTopAppBar.setNavigationOnClickListener {
            backToParentImpl()
        }
        mFabScrollToTop.setOnClickListener {
            mAppBarLayout.setExpanded(true, true)
            mRecyclerView.smoothScrollBy(-mRecyclerViewScrollPoxX, -mRecyclerViewScrollPoxY)
        }

        ViewCompat.setOnApplyWindowInsetsListener(contentView) { _, windowInsets ->
            val mask = WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout()
            val insets = windowInsets.getInsets(mask)
            mTopAppBar.updatePadding(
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

    private fun updateFileList(restoreScrollPos: Boolean) {
        BackgroundThread.executeGUI {
            showProgress()
            // Get folder contents in background thread
            BackgroundThread.postBackground {
                crEngineNGBinding?.let { cre ->
                    val f = File(mPath)
                    val list = cre.listFiles(f)
                    val flist = ArrayList<FileInfo>()
                    list?.let {
                        // TODO: filter unsupported files (if requested)
                        for (item in it) {
                            if (null != item) {
                                flist.add(FileInfo(item))
                            }
                        }
                        flist.sortWith(FileInfoComparator(fileSorting))
                    } ?: run {
                        log.debug("list is null")
                    }
                    BackgroundThread.postGUI {
                        var title = f.name
                        for (entry in StorageEnumerator.storageEntries) {
                            if (f.absolutePath == entry.path) {
                                title = entry.label
                                break
                            }
                        }
                        mTopAppBar.title = title
                        Utils.syncListByReference(mFileList, flist, mAdapter)
                        mAppBarLayout.setExpanded(true, true)
                        if (restoreScrollPos) {
                            if (mRecyclerViewPosStack.isNotEmpty()) {
                                val scrollPos = mRecyclerViewPosStack.pop()
                                mRecyclerView.scrollTo(0, 0)
                                mRecyclerView.smoothScrollBy(scrollPos.x, scrollPos.y)
                            }
                        } else {
                            if (mFabScrollToTop.isOrWillBeShown)
                                mFabScrollToTop.hide()
                            mRecyclerView.scrollToPosition(0)
                        }
                        hideProgress()
                    }
                } ?: run {
                    log.error("crEngineNGBinding is null!")
                }
            }
        }
    }

    private fun backToParentImpl(): Boolean {
        val file = File(mPath)
        file.parentFile?.let {
            if (it.isDirectory && it.canRead() && it.canExecute()) {
                mPath = it.absolutePath
                updateFileList(true)
                return true
            }
        }
        return false
    }

    private fun openBookInReaderViewImpl(fileInfo: FileInfo) {
        if (!fileInfo.isFileExists) {
            val dialog =
                MessageDialog(R.string.error, R.string.file_is_missing_it_may_have_been_deleted)
            dialog.setButton(MessageDialog.StandardButtons.Ok)
            dialog.showDialog(requireContext())
        } else if (!fileInfo.isFileReadable) {
            val dialog = MessageDialog(
                R.string.error,
                R.string.file_is_unavailable_may_not_have_read_permissions
            )
            dialog.setButton(MessageDialog.StandardButtons.Ok)
            dialog.showDialog(requireContext())
        } else {
            // open book for reading
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.Builder().scheme("file").path(fileInfo.pathNameWA).build(),
                    context,
                    ReaderActivity::class.java
                ).apply {
                    setPackage(requireContext().packageName)
                })
            if (finishWhenOpeningBook)
                requireActivity().finish()
        }
    }

    private class FileInfoComparator(private val fileSorting: FileSorting) : Comparator<FileInfo> {
        override fun compare(f1: FileInfo?, f2: FileInfo?): Int {
            if (null != f1 && null != f2) {
                if (f1.isDirectory && !f2.isDirectory)
                    return 1
                else if (!f1.isDirectory && f2.isDirectory)
                    return -1
                // Both directories or both files
                val f1Name = if (f1.isArchive) {
                    val f = File(f1.archiveName.toString())
                    f.name
                } else
                    f1.fileName.toString()
                val f2Name = if (f2.isArchive) {
                    val f = File(f2.archiveName.toString())
                    f.name
                } else
                    f2.fileName.toString()
                var compareRes = 0
                when (fileSorting.sortType) {
                    FileSortType.SortByName -> compareRes = f1Name.compareTo(f2Name)
                    FileSortType.SortNone -> compareRes = 0
                    FileSortType.SortByExt -> {
                        var f1Ext = ""
                        var f2Ext = ""
                        var pos = f1Name.lastIndexOf('.')
                        if (pos >= 0)
                            f1Ext = f1Name.substring(pos)
                        pos = f2Name.lastIndexOf('.')
                        if (pos >= 0)
                            f2Ext = f2Name.substring(pos)
                        compareRes = f1Ext.compareTo(f2Ext)
                        if (0 == compareRes)
                            compareRes = f1Name.compareTo(f2Name)
                    }

                    FileSortType.SortBySize -> {
                        compareRes = f1.size.compareTo(f2.size)
                        if (0 == compareRes)
                            compareRes = f1Name.compareTo(f2Name)
                    }

                    FileSortType.SortByDate -> {
                        compareRes = f1.modificationTime.compareTo(f2.modificationTime)
                        if (0 == compareRes)
                            compareRes = f1Name.compareTo(f2Name)
                    }
                }
                if (fileSorting.sortDesc)
                    compareRes = -compareRes
                return compareRes
            } else if (null == f1 && null == f2) {
                return 0
            } else if (null == f1) {
                return -1
            } else {
                return 1
            }
        }
    }

    companion object {
        private val log = SRLog.create("library.fs")
    }
}