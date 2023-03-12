import { timeStamp } from "console";
import { Tag, Task } from "../entities";

export interface Predicate {
  type: string;
  evaluate(task: Task): boolean;
}

class TagPredicate implements Predicate {
  type: string = "tag";
  private tag: Tag;

  constructor(tag: Tag) {
    this.tag = tag;
  }

  evaluate(task: Task): boolean {
    return task.tags.some((tag) => tag.name === this.tag.name);
  }
}

class OnlyTagPredicate implements Predicate {
  type: string = "onlytag";
  private tag: Tag;

  constructor(tag: Tag) {
    this.tag = tag;
  }

  evaluate(task: Task): boolean {
    return task.tags.length === 1 && task.tags[0].id === this.tag.id;
  }
}

class NoTagPredicate implements Predicate {
  type: string = "notag";

  evaluate(task: Task): boolean {
    return task.tags.length === 0;
  }
}

class BooleanPredicate implements Predicate {
  type: string = "boolean";
  private bool: boolean;

  constructor(bool: boolean) {
    this.bool = bool;
  }

  evaluate(task: Task): boolean {
    return this.bool;
  }
}

class NotPredicate implements Predicate {
  type: string = "not";
  private predicate: Predicate;

  constructor(predicate: Predicate) {
    this.predicate = predicate;
  }

  evaluate(task: Task): boolean {
    return !this.predicate.evaluate(task);
  }
}

class AndPredicate implements Predicate {
  type: string = "and";
  private predicates: Predicate[];

  constructor(predicates: Predicate[]) {
    this.predicates = predicates;
  }

  evaluate(task: Task): boolean {
    return this.predicates.reduce(
      (acc, cur) => acc && cur.evaluate(task),
      true
    );
  }
}

class OrPredicate implements Predicate {
  type: string = "or";
  private predicates: Predicate[];

  constructor(predicates: Predicate[]) {
    this.predicates = predicates;
  }

  evaluate(task: Task): boolean {
    return this.predicates.reduce(
      (acc, cur) => acc || cur.evaluate(task),
      false
    );
  }
}

export const tryParse = (obj: any): any => {
  if (Array.isArray(obj)) {
    return obj.map((i) => tryParse(i));
  }

  if (!obj.hasOwnProperty("type")) return obj;
  let target: any = new typeMapping[obj.type]();
  target = Object.assign(target, obj);

  for (const key in target) {
    target[key] = tryParse(target[key]);
  }

  return target;
};

// can we find a way to link the keys to the class, perhaps a static var?
const typeMapping: Record<string, any> = {
  tag: TagPredicate,
  onlytag: OnlyTagPredicate,
  notag: NoTagPredicate,
  boolean: BooleanPredicate,
  not: NotPredicate,
  and: AndPredicate,
  or: OrPredicate,
};

const PredicateContainer = {
  Tag: TagPredicate,
  OnlyTag: OnlyTagPredicate,
  NoTag: NoTagPredicate,
  Boolean: BooleanPredicate,
  Not: NotPredicate,
  And: AndPredicate,
  Or: OrPredicate,
};

export default PredicateContainer;
