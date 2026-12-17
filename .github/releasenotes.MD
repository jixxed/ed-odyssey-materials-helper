> :warning: **License Notice**\
> By downloading or using any binary from this release, you agree to the terms of the [End User License Agreement (EULA)](EULA.MD).\
> The EULA prohibits reverse engineering, extraction, or redistribution of proprietary components or embedded credentials and secrets.

:question: **What file should you download?**
If you are on Windows, you can install the auto updater msi file
If you are on Linux, you can install the auto updater deb or rpm file. If you are on an unsupported linux distro, you can download the portable autoupdater zip file.
If you are on MacOs, you can install the auto updater dmg file.

The auto updaters will check for a new version on launch.
The portable zip versions are used as update packages. You can run them standalone, but they are no longer truly portable as settings are stored on the local machine.

For MacOs the packages are unsigned and require you to run the following commands:
```shell
# for portable
$ xattr -d com.apple.quarantine "/Applications/Elite Dangerous Odyssey Materials Helper.app"
# for launcher
$ xattr -d com.apple.quarantine "/Applications/Elite Dangerous Odyssey Materials Helper Launcher.app"
# or via settings: Open app -> Privacy & Security -> Allow
```

:page_facing_up: **Release notes for this version:**
```
Fix modules stats:
- Guardian Power Distributor gives a 5% power plant bonus instead of 4% (Game UI is wrong)
- Corrections(minor) to:
  - Core: Power plant, FSD, Armour, Power Distributor
  - Hardpoint: AX Multi-cannon, Beam laser, Multi-cannon, Plasma accelerator, Pulse laser, Shock cannon
  - Optional: Fighter Hangar(15 instead of 30 vessels), Fuel scoop, Hatch breaker, Prospector, Shield generator
Rework damages and resistances:
- All damages and resistances are now individually shown
- Changed weapon stats progressbar to vertical to better fit text in multiple languages
Fix new merc blueprints progression
Add handling of new Surrender journal event
```