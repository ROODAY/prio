import { useState, useContext } from "react";
import {
  GoogleSignin,
  GoogleSigninButton,
  statusCodes
} from "@react-native-google-signin/google-signin";
import Realm from "realm";
import { realmApp } from "./realm";
import { Task } from "../types";


// Configure Google Auth
GoogleSignin.configure({
  webClientId: "241162368602-pmeph40eiqgrg6kld4pi0g4kuablh8qi.apps.googleusercontent.com",
});

type GoogleSignInButtonProps = {
  /**
   * Success callback to be run when user has logged in.
   */
  onLogin: Function;
}

const GoogleSignInButton: React.FC<GoogleSignInButtonProps> = ({ onLogin }) => {
  const [signinInProgress, setSigninInProgress] = useState(false);

  const signIn = async () => {
    setSigninInProgress(true);
    try {
      // Sign into Google
      await GoogleSignin.hasPlayServices();
      const { idToken } = await GoogleSignin.signIn();

      // use Google ID token to sign into Realm
      // @ts-ignore: We're in a try/catch anyways here
      const credential = Realm.Credentials.google({ idToken });
      const user = await realmApp.logIn(credential);
      const config = {
        schema: [Task.schema],
        sync: {
          user: realmApp.currentUser,
          partitionValue: realmApp.currentUser?.id,
        },
      };
      console.log("signed in as Realm user", user.id);
      // @ts-ignore
      onLogin(new Realm(config));
    } catch (error: any) {
      console.error("error", JSON.stringify(error))
      // handle errors
      if (error.code === statusCodes.SIGN_IN_CANCELLED) {
        // user cancelled the login flow
      } else if (error.code === statusCodes.IN_PROGRESS) {
        // operation (e.g. sign in) is in progress already
      } else if (error.code === statusCodes.PLAY_SERVICES_NOT_AVAILABLE) {
        // play services not available or outdated
      } else {
        // some other error happened
      }
    } finally {
      setSigninInProgress(false);
    }
  };

  // return Google Sign in button component
  return (
    <GoogleSigninButton
      style={{ width: 192, height: 48 }}
      size={GoogleSigninButton.Size.Wide}
      color={GoogleSigninButton.Color.Dark}
      onPress={signIn}
      disabled={signinInProgress}
    />
  );
}

export default GoogleSignInButton;
