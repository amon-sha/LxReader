#!/bin/bash

###########################################################################
#   LxReader, crengine-ng builder                                         #
#   Copyright (C) 2024-2026 Aleksey Chernov <valexlin@gmail.com>          #
#                                                                         #
#   This program is free software: you can redistribute it and/or modify  #
#   it under the terms of the GNU General Public License as published by  #
#   the Free Software Foundation, either version 3 of the License, or     #
#   (at your option) any later version.                                   #
#                                                                         #
#   This program is distributed in the hope that it will be useful,       #
#   but WITHOUT ANY WARRANTY; without even the implied warranty of        #
#   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the         #
#   GNU General Public License for more details.                          #
#                                                                         #
#   You should have received a copy of the GNU General Public License     #
#   along with this program.  If not, see <https://www.gnu.org/licenses/>.#
###########################################################################

#  In make.conf the following variables must be defined:
# ANDROID_HOME
# ANDROID_NDK_ROOT
# ANDROID_NDK_HOST_TAG
# ANDROID_CMAKE
#  optional
# MAKE_OPTS

#set -x

VERSION="0.9.15"
SRCFILE="crengine-ng-${VERSION}.tar.bz2"
SRCDIR="crengine-ng-${VERSION}"
SRCURL="https://gitlab.com/coolreader-ng/crengine-ng/-/archive/${VERSION}/${SRCFILE}"
SHA512="b4a1cfd39d6355e80db5fad77570e71c0f27ae9e90c28fa849c763b659d1ffc9a7b908e80e2254679c3677fc19339360e1a520eb37db698b2d4d9e80f16bc835"

PATCHES="
0001-Fixed-a-buffer-overflow-when-parsing-CSS-attributes-.patch
"

source ./make.conf

ANDROID_TOOLCHAIN_PATH_BIN="${ANDROID_NDK_ROOT}/toolchains/llvm/prebuilt/${ANDROID_NDK_HOST_TAG}/bin"
ANDROID_TOOLS_PATH_BIN="${ANDROID_NDK_ROOT}/prebuilt/${ANDROID_NDK_HOST_TAG}/bin:${ANDROID_CMAKE}/bin"
export PATH="${ANDROID_TOOLCHAIN_PATH_BIN}:${ANDROID_TOOLS_PATH_BIN}:${PATH}"

tmpd="./tmp"
libs_prefix_base=`realpath ../../native-libs/prefix`
target_dir_base=`realpath ../../native-libs`

die()
{
	echo $*
	exit 1
}

# lowercase $1
#buildtype=${1,,}
buildtype=`echo $1 | tr '[:upper:]' '[:lower:]'`
if [ "x${buildtype}" = "x" ]
then
	echo "You must specify build type, one of:"
	echo "  release"
	echo "  debug"
	echo "  relwithdebinfo"
	die "Terminated"
fi
shift
clean_mode=no
verbose_mode=no
while [ -n "$1"  ]
do
	if [ "x$1" = "x--clean" ]
	then
		clean_mode=yes
	elif [ "x$1" = "x--verbose" -o "x$1" = "x-V" ]
	then
		verbose_mode=yes
	fi
	shift
done

cmake_build_type=
prefix_prefix=
builddir_prefix=
case "${buildtype}" in
	release)
		cmake_build_type="Release"
		buildfir_prefix="release"
		prefix_prefix="${target_dir_base}/image"
		;;
	debug)
		cmake_build_type="Debug"
		buildfir_prefix="debug"
		prefix_prefix="${target_dir_base}/image-debug"
		;;
	relwithdebinfo|releasewithdebinfo)
		cmake_build_type="RelWithDebInfo"
		buildfir_prefix="relwithdebinfo"
		prefix_prefix="${target_dir_base}/image-relwithdebinfo"
		;;
	*)
		die "Invalid build type!"
esac

arch_list="arm64-v8a armeabi-v7a x86_64 x86"

arm64_thirdparty="aarch64-linux-android"
armeabi_v7a_thirdparty="arm-linux-androideabi"
x86_64_thirdparty="x86_64-linux-android"
x86_thirdparty="i686-linux-android"


warn()
{
	echo $*
}

_var_value_is_true()
{
	local ret=1
	case "${1}" in
	"yes"|"YES"|"y"|"Y")
		ret=0
		;;
	"true"|"TRUE"|"t"|"T")
		ret=0
		;;
	"on"|"ON")
		ret=0
		;;
	esac
	return $ret
}

do_fetch()
{
	pushd "${tmpd}"
	local exist=
	local valid=
	test -f "${SRCFILE}" && exist=y
	if [ "x${exist}" != "xy" ]
	then
		curl -f -L -O ${SRCURL} || warn "Failed to fetch sources!"
	fi
	test -f "${SRCFILE}" && exist=y
	if [ "x${exist}" = "xy" ]
	then
		# check sha512 summ
		echo "${SHA512} *${SRCFILE}" > "${SRCFILE}.sha512"
		shasum -c "${SRCFILE}.sha512" && valid=y
		rm -f "${SRCFILE}.sha512"
	fi
	if [ "x${valid}" != "xy" -a "x${exist}" = "xy" ]
	then
		rm -fv "${SRCFILE}"
	fi
	popd
	test "x$valid" = "xy" && return 0 || return 1
}

do_unpack()
{
	local tar_verbose_opts=
	local rm_verbose_opts=
	if [ "x${verbose_mode}" = "xyes" ]
	then
		tar_verbose_opts="-v"
		rm_verbose_opts="-v"
	fi
	local prep_file_mark=".prepared"
	pushd "$tmpd"
	local ret=
	test -f "${SRCDIR}" && exist=y
	if [ ! -d "${SRCDIR}" ]
	then
		rm -f "${prep_file_mark}"
		tar -xj ${tar_verbose_opts} -f ${SRCFILE}
		ret=$?
	else
		ret=0
	fi
	if [ $ret -ne 0 ]
	then
		rm -rf ${rm_verbose_opts} ./${SRCDIR}
	fi
	popd
	return $ret
}

do_prepare()
{
	local have_errors=
	local prep_file_mark=".prepared"
	if [ ! -f "${tmpd}/${prep_file_mark}" ]
	then
		# Apply patches
		pushd "${tmpd}/${SRCDIR}" || die
		for f in ${PATCHES}
		do
			echo "Applying patch ${f}..."
			local ff="../../patches/${f}"
			patch -p1 -i "${ff}" || have_errors=y
		done
		popd
		if [ "x${have_errors}" = "x" ]
		then
			echo "1" > "${tmpd}/${prep_file_mark}"
		fi
	fi
	test "x${have_errors}" = "x" && return 0 || return 1
}

do_clean()
{
	local rm_verbose_opts=
	local cmake_verbose_opts=
	if [ "x${verbose_mode}" = "xyes" ]
	then
		rm_verbose_opts="-v"
		cmake_verbose_opts="-v"
	fi
	rm ${rm_verbose_opts} *.log
	cmake --build . --target=clean $cmake_verbose_opts
	return $?
}

do_configure()
{
	# We cannot set CMAKE_FIND_ROOT_PATH_MODE_LIBRARY to "BOTH" 
	#  because there is a risk that libraries from the host system 
	#  will be found instead of the CMAKE_PREFIX_PATH path.
	# Therefore, specifying CMAKE_PREFIX_PATH does not make sense.
	# Therefore, we set CMAKE_FIND_ROOT_PATH to specify the
	#  location of dependency libraries.
	cmake -G "${CMAKE_GENERATOR}" \
		-DCMAKE_BUILD_TYPE=${cmake_build_type} \
		-DCMAKE_INSTALL_PREFIX="${prefix}" \
		-DCMAKE_FIND_ROOT_PATH="${libs_prefix}" \
		${cmake_add_args} \
		-DBUILD_SHARED_LIBS=OFF \
		-DADD_DEBUG_EXTRA_OPTS=OFF \
		-DDOC_DATA_COMPRESSION_LEVEL=3 \
		-DDOC_BUFFER_SIZE=0x1000000 \
		-DENABLE_LARGEFILE_SUPPORT=ON \
		-DUSE_COLOR_BACKBUFFER=ON \
		-DUSE_LOCALE_DATA=ON \
		-DLDOM_USE_OWN_MEM_MAN=OFF \
		-DWITH_LIBPNG=ON \
		-DWITH_LIBJPEG=ON \
		-DWITH_LIBWEBP=ON \
		-DWITH_LIBJXL=OFF \
		-DWITH_FREETYPE=ON \
		-DWITH_HARFBUZZ=ON \
		-DWITH_LIBUNIBREAK=ON \
		-DWITH_FRIBIDI=ON \
		-DWITH_ZSTD=ON \
		-DWITH_UTF8PROC=ON \
		-DWITH_FONTCONFIG=OFF \
		-Dzstd_USE_STATIC_LIBS=ON \
		-DFriBidi_USE_STATIC_LIBS=ON \
		-Dharfbuzz_USE_STATIC_LIBS=ON \
		-DJXL_USE_STATIC_LIBS=ON \
		-Dlibunibreak_USE_STATIC_LIBS=ON \
		-DUSE_GIF=ON \
		-DUSE_NANOSVG=ON \
		-DUSE_CHM=ON \
		-DUSE_ANTIWORD=ON \
		-DUSE_SHASUM=ON \
		-DUSE_CMARK_GFM=OFF \
		-DUSE_MD4C=ON \
		-DBUILD_TOOLS=OFF \
		-DENABLE_UNITTESTING=OFF \
		-DENABLE_LTO=OFF \
		"${tmpd}/${SRCDIR}" 2>&1 | tee conf.log
	return ${PIPESTATUS[0]}
}

do_make()
{
	local cmake_verbose_opts=
	if [ "x${verbose_mode}" = "xyes" ]
	then
		cmake_verbose_opts="--verbose"
	fi
	cmake --build . ${MAKE_OPTS} ${cmake_verbose_opts} 2>&1 | tee make.log
	return ${PIPESTATUS[0]}
}

do_install()
{
	local cmake_verbose_opts=
	if [ "x${verbose_mode}" = "xyes" ]
	then
		cmake_verbose_opts="--verbose"
	fi
	cmake --build . ${MAKE_OPTS} --target=install ${cmake_verbose_opts} 2>&1 | tee install.log
	return ${PIPESTATUS[0]}
}

do_strip()
{
	local strip_verbose_opts=
	if [ "x${verbose_mode}" = "xyes" ]
	then
		strip_verbose_opts="-v"
	fi
	local target1="${prefix}/lib/libcrengine-ng.a"
	local target2="${prefix}/lib/libcrengine-ng.so"
	local strip_exe=
	local strip_args="--strip-debug ${strip_verbose_opts}"
	local have_strip=
	case "${arch}" in
	"arm64-v8a")
		strip_exe="${ANDROID_TOOLCHAIN_PATH_BIN}/aarch64-linux-android-strip"
		;;
	"armeabi-v7a")
		strip_exe="${ANDROID_TOOLCHAIN_PATH_BIN}/arm-linux-androideabi-strip"
		;;
	"x86_64")
		strip_exe="${ANDROID_TOOLCHAIN_PATH_BIN}/x86_64-linux-android-strip"
		;;
	"x86")
		strip_exe="${ANDROID_TOOLCHAIN_PATH_BIN}/i686-linux-android-strip"
		;;
	esac
	which ${strip_exe} > /dev/null 2>&1 && have_strip=yes
	if [ "x${have_strip}" != "xyes" ]
	then
		strip_exe="${ANDROID_TOOLCHAIN_PATH_BIN}/llvm-objcopy"
		strip_args="--strip-debug"
		which ${strip_exe} > /dev/null 2>&1 && have_strip=yes
	fi
	if [ "x${have_strip}" != "xyes" ]
	then
		echo "I'm sorry, 'strip' tool not found, skipping..."
		return 0
	fi
	if [ -f "${target1}" ]
	then
		${strip_exe} $strip_args "${target1}" 2>&1 | tee strip-debug.log
	fi
	if [ -f "${target2}" ]
	then
		${strip_exe} $strip_args "${target2}" 2>&1 | tee -a strip-debug.log
	fi
}

mkdir -p "${tmpd}" || die "mkdir failed!"
tmpd=`realpath ${tmpd}`
do_fetch || die "fetch failed!"
do_unpack || die "unpack failed"
do_prepare || die "prepare failed"

which ninja > /dev/null 2>&1 && have_ninja=yes
if [ "x${have_ninja}" = "xyes" ]
then
	CMAKE_GENERATOR="Ninja"
fi
if [ -z "${CMAKE_GENERATOR}" ]
then
	case "${ANDROID_NDK_HOST_TAG}" in
	windows-*)
		case "$SHELL" in
		*bash|*sh)
			CMAKE_GENERATOR="MSYS Makefiles"
			;;
		*)
			CMAKE_GENERATOR="MinGW Makefiles"
			;;
		esac
		;;
	*)
		CMAKE_GENERATOR="Unix Makefiles"
		;;
	esac
fi
export CMAKE_GENERATOR

for arch in $arch_list
do
	prefix="${prefix_prefix}/${arch}"
	build_dir="${buildfir_prefix}-${arch}"
	if [ ! -d "${build_dir}" ]
	then
		mkdir "${build_dir}" || die "mkdir failed!"
	fi
	pushd "${build_dir}"

	case "${arch}" in
	"arm64-v8a")
		libs_prefix="${libs_prefix_base}/${arm64_thirdparty}"
		;;
	"armeabi-v7a")
		libs_prefix="${libs_prefix_base}/${armeabi_v7a_thirdparty}"
		;;
	"x86_64")
		libs_prefix="${libs_prefix_base}/${x86_64_thirdparty}"
		;;
	"x86")
		libs_prefix="${libs_prefix_base}/${x86_thirdparty}"
		;;
	esac

	export PKG_CONFIG_PATH="${libs_prefix}/lib/pkgconfig"
	cmake_toolchain_file=${ANDROID_NDK_ROOT}/build/cmake/android.toolchain.cmake
	cmake_add_args="-DCMAKE_TOOLCHAIN_FILE=${cmake_toolchain_file} -DANDROID_ABI=${arch} -DANDROID_PLATFORM=android-21 -DANDROID_STL=c++_static"
	if _var_value_is_true "${ANDROID_PAGE_SIZE_16K}"
	then
		cmake_add_args="${cmake_add_args} -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON"
	fi
	export cmake_add_args
	export prefix
	export libs_prefix

	if [ "x${clean_mode}" = "xyes" ]
	then
		do_clean || warn "cleanup failed!"
	fi
	do_configure || die "configure failed!"
	do_make || die "make failed!"
	do_install || die "install failed!"
	if [ "x${buildtype}" = "xrelease" ]
	then
		do_strip || die "strip failed!"
	fi

	popd

	# Cleanup
	rm_verbose_opts=
	if [ "x${verbose_mode}" = "xyes" ]
	then
		rm_verbose_opts="-v"
	fi
	if [ "x${clean_mode}" = "xyes" ]
	then
		rm -rf ${rm_verbose_opts} "./${build_dir}"
	fi
done
