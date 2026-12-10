{
  pkgs,
  lib,
  config,
  inputs,
  ...
}:

{
  # https://devenv.sh/packages/
  packages = [ pkgs.git ];

  android = {
    enable = true;
    platforms.version = [ "36-1" ];
    ndk = {
      enable = true;
      version = ["28.2.13676358"];
    };
    buildTools.version = [ "36.0.0" ];
  };
}
