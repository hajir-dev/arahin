// SHA-256 of the certificate that signs the Android app, in capitals without colons. Wear Engine only accepts messages from this app.
// This is the release key that android/release.sh uses. Builds from android/build.sh are signed with a debug key and are refused.
export var FINGERPRINT = '4D6D5259BE6566FB14DFF1D8AACEE6A4BA1D417F4944D7BF2A1C04A362D6B89F'
