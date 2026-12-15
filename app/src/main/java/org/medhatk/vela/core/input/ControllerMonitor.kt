package org.medhatk.vela.core.input

import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live hardware controller monitor backed by Android's [InputManager.InputDeviceListener].
 *
 * Automatically detects Bluetooth controllers, USB OTG gamepads, and built-in gaming handheld
 * controls on connect/disconnect and updates [activeController] in real time while ignoring
 * virtual devices, sensors, and touchscreens.
 */
class ControllerMonitor(context: Context) {

    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
    private val _activeController = MutableStateFlow(ConnectedController())
    val activeController: StateFlow<ConnectedController> = _activeController.asStateFlow()

    private val listener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshConnectedControllers(preferredId = deviceId)
        override fun onInputDeviceChanged(deviceId: Int) = refreshConnectedControllers(preferredId = deviceId)
        override fun onInputDeviceRemoved(deviceId: Int) = refreshConnectedControllers(preferredId = null)
    }

    init {
        refreshConnectedControllers(preferredId = null)
        inputManager?.registerInputDeviceListener(listener, Handler(Looper.getMainLooper()))
    }

    fun onInputDeviceSeen(device: InputDevice?) {
        if (device == null || !isRealGameController(device)) return
        val current = _activeController.value
        if (current.deviceId != device.id) {
            _activeController.value = toConnectedController(device)
        }
    }

    fun refreshConnectedControllers(preferredId: Int? = null) {
        val manager = inputManager ?: return
        val controllers = manager.inputDeviceIds.toList()
            .mapNotNull { id -> manager.getInputDevice(id) }
            .filter(::isRealGameController)

        val chosen = preferredId?.let { id -> controllers.firstOrNull { it.id == id } }
            ?: controllers.firstOrNull { it.id == _activeController.value.deviceId }
            ?: controllers.firstOrNull { isExternalDevice(it) }
            ?: controllers.firstOrNull()

        _activeController.value = chosen?.let(::toConnectedController) ?: ConnectedController()
    }

    fun close() {
        runCatching { inputManager?.unregisterInputDeviceListener(listener) }
    }

    private fun toConnectedController(device: InputDevice): ConnectedController = ConnectedController(
        family = ControllerClassifier.classify(device.vendorId, device.name.orEmpty()),
        deviceName = device.name.orEmpty(),
        deviceId = device.id,
        isExternal = isExternalDevice(device),
    )

    private fun isRealGameController(device: InputDevice): Boolean {
        val sources = device.sources
        val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (device.isVirtual || (!isGamepad && !isJoystick)) return false
        val keys = device.hasKeys(
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_BUTTON_L1,
        )
        return isGamepad || keys.any { it }
    }

    private fun isExternalDevice(device: InputDevice): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) device.isExternal else true
}
