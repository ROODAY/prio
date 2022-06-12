import React from 'react';
import Realm from 'realm';

const appId = 'prio-fkiqy';
const appConfig = {
  id: appId,
  timeout: 10000,
};

export const realmApp = new Realm.App(appConfig)
export const RealmContext = React.createContext<Realm | undefined>(undefined);
