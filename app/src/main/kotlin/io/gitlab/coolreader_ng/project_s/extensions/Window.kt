/*
 * book reader based on crengine-ng
 * Copyright (C) 2024,2026 by Aleksey Chernov <valexlin@gmail.com>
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

package io.gitlab.coolreader_ng.project_s.extensions

import android.view.Window
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

val Window.inFullscreenMode: Boolean
    get() {
        ViewCompat.getRootWindowInsets(this.decorView)?.let {
            return !it.isVisible(WindowInsetsCompat.Type.statusBars()) &&
                    !it.isVisible(WindowInsetsCompat.Type.navigationBars())
        }
        return false
    }
