import Realm from 'realm';
import React from "react";

const appId = 'prio-fkiqy';
const appConfig = {
  id: appId,
  timeout: 10000,
};

const RealmContext = React.createContext<Realm.App>(new Realm.App(appConfig));
export default RealmContext;
