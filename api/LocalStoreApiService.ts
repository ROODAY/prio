import { LocalStoreAdapter, ClientDoc } from "@w11k/diff-patch-sync/dist/core/diff-patch-sync-interfaces";
import { Platform } from "react-native";
import * as SQLite from "expo-sqlite";
import { Task } from '../types';

function openDatabase() {
  if (Platform.OS === "web") {
    return {
      transaction: () => {
        return {
          executeSql: () => { },
        };
      },
    };
  }

  const db = SQLite.openDatabase("tasks.db");

  db.transaction(
    function (tx) {
      tx.executeSql("CREATE TABLE IF NOT EXISTS Tasks (id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL, description TEXT, status TEXT NOT NULL)");
      tx.executeSql("CREATE TABLE IF NOT EXISTS Documents (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)");
    },
    function (error) {
      console.error("failed to init db", error.message);
    },
    function () {
      console.log('Init database OK');
    }
  );
  return db;
}

const db = openDatabase();

export class LocalStoreApiService implements LocalStoreAdapter<Task> {
  storeLocalData(document: ClientDoc<Task>): Promise<any> {
    return new Promise((resolve, reject) => {
      console.log("saving doc into local store");
      db.transaction((tx) => {
        tx.executeSql(
          "INSERT INTO Documents (payload, id) VALUES (?, ?)",
          [JSON.stringify(document), document.localShadow.clientReplicaId],
          (_, resultSet) => resolve(resultSet),
          (_, error) => { reject(error); return false },
        )
      }, (error) => reject(error))
    });
  }

  getLocalData(): Promise<ClientDoc<Task>> {
    return new Promise<ClientDoc<Task>>((resolve, reject) => {
      db.transaction((tx) => {
        tx.executeSql(
          "SELECT * FROM Documents",
          undefined,
          (_, { rows: { _array } }) => {
            const clientDoc = _array.reduce((_, cur) => cur, undefined);
            //if (clientDoc !== undefined) console.log("from db:", JSON.parse(clientDoc.payload));
            // @ts-ignore
            resolve(clientDoc !== undefined ? JSON.parse(clientDoc.payload) as ClientDoc<Task> : undefined);
          }

        )
      }, (err) => console.error("failed to get tasks", err.message));
    });
  }

  updateLocalData(document: ClientDoc<Task>): Promise<any> {
    return new Promise((resolve, reject) => {
      console.log("updating doc into local store");
      db.transaction((tx) => {
        tx.executeSql(
          "UPDATE Documents SET payload = ? WHERE id = ?",
          [JSON.stringify(document), document.localShadow.clientReplicaId],
          (_, resultSet) => resolve(resultSet),
          (_, error) => { reject(error); return false },
        )
      }, (error) => reject(error))
    });
  }
}
