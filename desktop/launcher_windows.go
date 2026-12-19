//go:build windows

// A relative-path launcher for the bundled, unmodified Windows JRE.
package main

import (
	"os"
	"os/exec"
	"path/filepath"
	"syscall"
	"unsafe"
)

func run() error {
	exe, err := os.Executable()
	if err != nil {
		return err
	}
	root := filepath.Dir(exe)
	java := filepath.Join(root, "runtime", "bin", "javaw.exe")
	cmd := exec.Command(java, "-jar", filepath.Join(root, "ZamLink.jar"))
	cmd.Dir = root
	return cmd.Run()
}

func main() {
	if err := run(); err != nil {
		title, _ := syscall.UTF16PtrFromString("ZamLink")
		message, _ := syscall.UTF16PtrFromString("ZamLink could not start. Extract the complete ZIP before launching.\n" + err.Error())
		syscall.NewLazyDLL("user32.dll").NewProc("MessageBoxW").Call(0, uintptr(unsafe.Pointer(message)), uintptr(unsafe.Pointer(title)), 0x10)
		os.Exit(1)
	}
}
