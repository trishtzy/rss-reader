{
  description = "Android RSS reader and development environment";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixpkgs-unstable";
    systems.url = "github:nix-systems/default";
    devenv.url = "github:cachix/devenv";
  };

  outputs = { nixpkgs, devenv, systems, ... } @ inputs:
    let
      forEachSystem = nixpkgs.lib.genAttrs (import systems);
    in
    {
      devShells = forEachSystem
        (system:
          let
            pkgs = nixpkgs.legacyPackages.${system};
          in
          {
            default = devenv.lib.mkShell {
              inherit inputs pkgs;
              modules = [
                {
                  # Node runs the fixture server used by the Android tests.
                  packages = [ pkgs.git pkgs.nodejs_22 ];

                  languages.java = {
                    enable = true;
                    jdk.package = pkgs.jdk17;
                  };

                  # The Android SDK itself is not managed by Nix. Use the one
                  # Android Studio or sdkmanager installed, unless already set.
                  enterShell = ''
                    if [ -z "''${ANDROID_HOME:-}" ]; then
                      case "$(uname -s)" in
                        Darwin) export ANDROID_HOME="$HOME/Library/Android/sdk" ;;
                        *) export ANDROID_HOME="$HOME/Android/Sdk" ;;
                      esac
                    fi
                    export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
                    [ -d "$ANDROID_HOME" ] || echo "Android SDK not found at $ANDROID_HOME"
                    echo "RSS reader: ./gradlew installDebug"
                  '';
                }
              ];
            };
          });
    };
}
