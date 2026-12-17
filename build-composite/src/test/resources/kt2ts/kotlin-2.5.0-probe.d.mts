type Nullable<T> = T | null | undefined
declare function KtSingleton<T>(): T & (abstract new() => any);
export declare interface KtList<out E> /* extends Collection<E> */ {
    asJsReadonlyArrayView(): ReadonlyArray<E>;
    readonly __doNotUseOrImplementIt: {
        readonly "kotlin.collections.KtList": unique symbol;
    };
}
export declare namespace KtList {
    function fromJsArray<E>(array: ReadonlyArray<E>): KtList<E>;
}
export declare function probeCall(handler: ProbeHandler<string, number>): Promise<number>;
export declare function probeAny(raw: any, maybe: Nullable<any>): any;
export declare interface ProbeHandler<in T, out R> {
    handle(msg: T): Promise<R>;
    readonly __doNotUseOrImplementIt: {
        readonly "io.komune.gradle.sandbox.probe.ProbeHandler": unique symbol;
    };
}
export declare class ProbeHolder {
    constructor(anything: any, maybeAnything: Nullable<any>, plain: (p0: string) => number, tags: KtList<string>, at: any/* Instant */, maybeAt: Nullable<any>/* Nullable<Instant> */);
    run(input: string): Promise<number>;
    get anything(): any;
    get maybeAnything(): Nullable<any>;
    get plain(): (p0: string) => number;
    get tags(): KtList<string>;
    get at(): any/* Instant */;
    get maybeAt(): Nullable<any>/* Nullable<Instant> */;
}
export declare namespace ProbeHolder {
    /** @deprecated $metadata$ is used for internal purposes, please don't use it in your code, because it can be removed at any moment */
    namespace $metadata$ {
        const constructor: abstract new () => ProbeHolder;
    }
    abstract class Companion extends KtSingleton<Companion.$metadata$.constructor>() {
        private constructor();
    }
    namespace Companion {
        /** @deprecated $metadata$ is used for internal purposes, please don't use it in your code, because it can be removed at any moment */
        namespace $metadata$ {
            abstract class constructor {
                get KIND(): string;
                private constructor();
            }
        }
    }
}
export declare class ProbeId {
    constructor(value: string);
    equals(other: Nullable<any>): boolean;
    hashCode(): number;
    toString(): string;
    get value(): string;
}
export declare namespace ProbeId {
    /** @deprecated $metadata$ is used for internal purposes, please don't use it in your code, because it can be removed at any moment */
    namespace $metadata$ {
        const constructor: abstract new () => ProbeId;
    }
}
export declare abstract class ProbeObject {
    static readonly getInstance: () => typeof ProbeObject.$metadata$.type;
    private constructor();
}
export declare namespace ProbeObject {
    abstract class Nested extends KtSingleton<Nested.$metadata$.constructor>() {
        private constructor();
    }
    namespace Nested {
        /** @deprecated $metadata$ is used for internal purposes, please don't use it in your code, because it can be removed at any moment */
        namespace $metadata$ {
            abstract class constructor {
                get name(): string;
                private constructor();
            }
        }
    }
}
export declare namespace ProbeObject {
    /** @deprecated $metadata$ is used for internal purposes, please don't use it in your code, because it can be removed at any moment */
    namespace $metadata$ {
        abstract class type extends KtSingleton<constructor>() {
            private constructor();
        }
        abstract class constructor {
            get answer(): number;
            private constructor();
        }
    }
}
export declare function probeDynamic(raw: any): any;
export declare function probeAliases(tags: ProbeTags, mapper: ProbeMapper): number;
export declare type ProbeTags = KtList<string>;
export declare type ProbeMapper = (p0: string) => number;
