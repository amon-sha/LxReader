
# Metadata & build instructions for deploy script

PN="freetype"
PV="2.13.3"
# package revision: when patchset is changed (but not version), increase it
# when version changed, reset to "1".
REV="1"
SRCFILE="${PN}-${PV}.tar.xz"
SHA512="600828d7756c8cfa974448ef34ee0db573fb8cfdb2dc1e0358b63c44a03bfd7e3d4384424b9cc5e4749034f60231a550c4b7fcb46694fcacea218787ce305504"
URL="https://download.savannah.gnu.org/releases/${PN}/${SRCFILE}"

SOURCESDIR="${PN}-${PV}"

PATCHES=

#src_configure() {
#	cd "${BUILDDIR}" || die "chdir failed!"
#	local add_args=
#	case "${CTARGET}" in
#	*-apple-macos*)
#		add_args="${add_args} --with-fsspec --with-fsref --with-quickdraw-toolbox --with-quickdraw-carbon --with-ats"
#		;;
#	esac
#	if [ -n "${CHOST}" ]
#	then
#		add_args="${add_args} --host=${CHOST} --target=${CHOST}"
#	fi
#	../${SOURCESDIR}/configure --prefix=${PREFIX} --enable-static --disable-shared \
#		--with-zlib=yes --with-bzip2=no --with-png=yes --with-harfbuzz=yes --with-brotli=no \
#		${add_args}
#}

src_configure() {
	cd "${BUILDDIR}" || die "chdir failed!"
	cmake -G"${CMAKE_GENERATOR}" \
		-DCMAKE_BUILD_TYPE=Release \
		-DCMAKE_INSTALL_PREFIX="${PREFIX}" \
		-DBUILD_SHARED_LIBS=OFF \
		-DFT_REQUIRE_ZLIB=ON \
		-DFT_DISABLE_BZIP2=ON \
		-DFT_REQUIRE_PNG=ON \
		-DFT_REQUIRE_HARFBUZZ=ON \
		-DFT_DISABLE_BROTLI=ON \
		-DPNG_PNG_INCLUDE_DIR="${PREFIX}/include/" \
		-DPNG_LIBRARY="${PREFIX}/lib/libpng16.a" \
		-DHarfBuzz_INCLUDE_DIR="${PREFIX}/include/harfbuzz" \
		-DHarfBuzz_LIBRARY="${PREFIX}/lib/libharfbuzz.a" \
		${CMAKE_ADD_ARGS} \
		-DCMAKE_C_FLAGS="${CFLAGS}" \
		-DCMAKE_CXX_FLAGS="${CXXFLAGS}" \
		../${SOURCESDIR}
}

src_compile() {
	cd "${BUILDDIR}" || die "chdir failed!"
	domake VERBOSE=1 || die "make failed!"
}

src_install() {
	cd "${BUILDDIR}" || die "chdir failed!"
	domake install || die "make install failed!"
}
